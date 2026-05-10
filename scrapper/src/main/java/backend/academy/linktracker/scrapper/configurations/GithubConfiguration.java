package backend.academy.linktracker.scrapper.configurations;

import backend.academy.linktracker.scrapper.clients.github.GithubApi;
import backend.academy.linktracker.scrapper.properties.GithubProperties;
import java.net.http.HttpClient;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.support.RestClientAdapter;
import org.springframework.web.service.invoker.HttpServiceProxyFactory;

@Configuration
public class GithubConfiguration {

    private static final String GITHUB_REST_HTTP_CLIENT_BEAN = "githubRestHttpClient";

    @Bean(GITHUB_REST_HTTP_CLIENT_BEAN)
    public RestClient githubRestClient(GithubProperties properties, HttpResilienceFactory resilienceFactory) {
        return buildGithubRestClient(properties, resilienceFactory.interceptor("github"));
    }

    public RestClient githubRestClient(GithubProperties properties) {
        return buildGithubRestClient(properties, null);
    }

    public RestClient githubRestClient(
            GithubProperties properties, ResilientClientHttpRequestInterceptor resilienceInterceptor) {
        return buildGithubRestClient(properties, resilienceInterceptor);
    }

    private RestClient buildGithubRestClient(
            GithubProperties properties, ResilientClientHttpRequestInterceptor resilienceInterceptor) {
        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(properties.getConnectTimeout())
                .build();

        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(properties.getReadTimeout());

        String token = normalizeToken(properties.getToken());

        RestClient.Builder builder = RestClient.builder()
                .baseUrl(properties.getUrl())
                .defaultHeader(HttpHeaders.ACCEPT, MediaType.APPLICATION_JSON_VALUE)
                .defaultHeader("X-GitHub-Api-Version", "2022-11-28")
                .requestFactory(requestFactory);

        if (resilienceInterceptor != null) {
            builder.requestInterceptor(resilienceInterceptor);
        }

        if (!token.isBlank()) {
            builder.defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + token);
        }

        return builder.build();
    }

    @Bean
    public GithubApi githubApi(@Qualifier(GITHUB_REST_HTTP_CLIENT_BEAN) RestClient githubRestClient) {
        HttpServiceProxyFactory proxyFactory = HttpServiceProxyFactory.builderFor(
                        RestClientAdapter.create(githubRestClient))
                .build();
        return proxyFactory.createClient(GithubApi.class);
    }

    private String normalizeToken(String token) {
        if (token == null) {
            return "";
        }

        String normalized = token.trim();
        if (normalized.regionMatches(true, 0, "Bearer ", 0, "Bearer ".length())) {
            normalized = normalized.substring("Bearer ".length()).trim();
        }

        return normalized;
    }
}
