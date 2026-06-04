package backend.academy.linktracker.bot.filters;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import backend.academy.linktracker.bot.properties.RateLimitingProperties;
import jakarta.servlet.FilterChain;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class IpRateLimitingFilterTest {

    @Test
    void doFilter_whenLimitExceededForSameRemoteAddress_thenReturnsTooManyRequests() throws Exception {
        IpRateLimitingFilter filter = new IpRateLimitingFilter(properties(2));

        MockHttpServletResponse firstResponse = filter(filter, request("127.0.0.1"));
        MockHttpServletResponse secondResponse = filter(filter, request("127.0.0.1"));
        FilterResult thirdResult = filterWithChain(filter, request("127.0.0.1"));

        assertThat(firstResponse.getStatus()).isEqualTo(HttpStatus.OK.value());
        assertThat(secondResponse.getStatus()).isEqualTo(HttpStatus.OK.value());
        assertThat(thirdResult.response().getStatus()).isEqualTo(HttpStatus.TOO_MANY_REQUESTS.value());
        verify(thirdResult.filterChain(), never()).doFilter(Mockito.any(), Mockito.any());
    }

    @Test
    void doFilter_whenRequestsComeFromDifferentIps_thenUsesSeparateBuckets() throws Exception {
        IpRateLimitingFilter filter = new IpRateLimitingFilter(properties(1));

        MockHttpServletResponse firstResponse = filter(filter, request("127.0.0.1"));
        MockHttpServletResponse secondResponse = filter(filter, request("127.0.0.2"));

        assertThat(firstResponse.getStatus()).isEqualTo(HttpStatus.OK.value());
        assertThat(secondResponse.getStatus()).isEqualTo(HttpStatus.OK.value());
    }

    @Test
    void doFilter_whenForwardedForHeaderIsPresent_thenUsesFirstForwardedIp() throws Exception {
        IpRateLimitingFilter filter = new IpRateLimitingFilter(properties(1));

        MockHttpServletRequest firstRequest = request("127.0.0.1");
        firstRequest.addHeader("X-Forwarded-For", "10.0.0.1, 10.0.0.2");
        MockHttpServletRequest secondRequest = request("127.0.0.2");
        secondRequest.addHeader("X-Forwarded-For", "10.0.0.1, 10.0.0.3");

        MockHttpServletResponse firstResponse = filter(filter, firstRequest);
        MockHttpServletResponse secondResponse = filter(filter, secondRequest);

        assertThat(firstResponse.getStatus()).isEqualTo(HttpStatus.OK.value());
        assertThat(secondResponse.getStatus()).isEqualTo(HttpStatus.TOO_MANY_REQUESTS.value());
    }

    @Test
    void doFilter_whenRequestPathIsExcluded_thenSkipsRateLimiting() throws Exception {
        IpRateLimitingFilter filter = new IpRateLimitingFilter(properties(1));

        MockHttpServletResponse firstResponse = filter(filter, request("127.0.0.1", "/actuator/health"));
        MockHttpServletResponse secondResponse = filter(filter, request("127.0.0.1", "/actuator/health"));
        MockHttpServletResponse protectedResponse = filter(filter, request("127.0.0.1", "/updates"));

        assertThat(firstResponse.getStatus()).isEqualTo(HttpStatus.OK.value());
        assertThat(secondResponse.getStatus()).isEqualTo(HttpStatus.OK.value());
        assertThat(protectedResponse.getStatus()).isEqualTo(HttpStatus.OK.value());
    }

    private static RateLimitingProperties properties(long capacity) {
        RateLimitingProperties properties = new RateLimitingProperties();
        properties.setCapacity(capacity);
        properties.setRefillTokens(capacity);
        properties.setRefillPeriod(Duration.ofMinutes(1));
        properties.setExcludedPaths(List.of("/actuator/**"));
        return properties;
    }

    private static MockHttpServletRequest request(String remoteAddress) {
        return request(remoteAddress, "/");
    }

    private static MockHttpServletRequest request(String remoteAddress, String requestUri) {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRemoteAddr(remoteAddress);
        request.setRequestURI(requestUri);
        return request;
    }

    private static MockHttpServletResponse filter(IpRateLimitingFilter filter, MockHttpServletRequest request)
            throws Exception {
        return filterWithChain(filter, request).response();
    }

    private static FilterResult filterWithChain(IpRateLimitingFilter filter, MockHttpServletRequest request)
            throws Exception {
        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain filterChain = Mockito.mock(FilterChain.class);

        filter.doFilter(request, response, filterChain);

        return new FilterResult(response, filterChain);
    }

    private record FilterResult(MockHttpServletResponse response, FilterChain filterChain) {}
}
