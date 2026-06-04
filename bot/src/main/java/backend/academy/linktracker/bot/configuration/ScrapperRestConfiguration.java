package backend.academy.linktracker.bot.configuration;

import backend.academy.linktracker.bot.clients.scrapper.ScrapperRestApi;
import backend.academy.linktracker.bot.properties.ScrapperRestProperties;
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
public class ScrapperRestConfiguration {

    private static final String SCRAPPER_REST_HTTP_CLIENT_BEAN = "scrapperRestHttpClient";

    @Bean(SCRAPPER_REST_HTTP_CLIENT_BEAN)
    public RestClient scrapperRestClient(ScrapperRestProperties properties, HttpResilienceFactory resilienceFactory) {
        return buildScrapperRestClient(properties, resilienceFactory.interceptor("scrapper"));
    }

    public RestClient scrapperRestClient(ScrapperRestProperties properties) {
        return buildScrapperRestClient(properties, null);
    }

    public RestClient scrapperRestClient(
            ScrapperRestProperties properties, ResilientClientHttpRequestInterceptor resilienceInterceptor) {
        return buildScrapperRestClient(properties, resilienceInterceptor);
    }

    private RestClient buildScrapperRestClient(
            ScrapperRestProperties properties, ResilientClientHttpRequestInterceptor resilienceInterceptor) {
        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(properties.getConnectTimeout())
                .build();

        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(properties.getReadTimeout());

        RestClient.Builder builder = RestClient.builder()
                .baseUrl(properties.getUrl())
                .defaultHeader(HttpHeaders.ACCEPT, MediaType.APPLICATION_JSON_VALUE)
                .requestFactory(requestFactory);

        if (resilienceInterceptor != null) {
            builder.requestInterceptor(resilienceInterceptor);
        }

        return builder.build();
    }

    @Bean
    public ScrapperRestApi scrapperApi(@Qualifier(SCRAPPER_REST_HTTP_CLIENT_BEAN) RestClient scrapperRestClient) {
        HttpServiceProxyFactory proxyFactory = HttpServiceProxyFactory.builderFor(
                        RestClientAdapter.create(scrapperRestClient))
                .build();
        return proxyFactory.createClient(ScrapperRestApi.class);
    }
}
