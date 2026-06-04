package backend.academy.linktracker.scrapper.configurations;

import backend.academy.linktracker.scrapper.clients.stackoverflow.StackoverflowApi;
import backend.academy.linktracker.scrapper.properties.StackoverflowProperties;
import java.net.URI;
import java.net.http.HttpClient;
import java.util.List;
import org.jspecify.annotations.NonNull;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.http.client.support.HttpRequestWrapper;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.support.RestClientAdapter;
import org.springframework.web.service.invoker.HttpServiceProxyFactory;
import org.springframework.web.util.UriComponentsBuilder;

@Configuration
public class StackoverflowConfiguration {

    private static final String STACKOVERFLOW_REST_HTTP_CLIENT_BEAN = "stackoverflowRestHttpClient";

    @Bean(STACKOVERFLOW_REST_HTTP_CLIENT_BEAN)
    public RestClient stackoverflowRestClient(
            StackoverflowProperties properties, HttpResilienceFactory resilienceFactory) {
        return buildStackoverflowRestClient(properties, resilienceFactory.interceptor("stackoverflow"));
    }

    public RestClient stackoverflowRestClient(StackoverflowProperties properties) {
        return buildStackoverflowRestClient(properties, null);
    }

    public RestClient stackoverflowRestClient(
            StackoverflowProperties properties, ResilientClientHttpRequestInterceptor resilienceInterceptor) {
        return buildStackoverflowRestClient(properties, resilienceInterceptor);
    }

    private RestClient buildStackoverflowRestClient(
            StackoverflowProperties properties, ResilientClientHttpRequestInterceptor resilienceInterceptor) {
        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(properties.getConnectTimeout())
                .build();

        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(properties.getReadTimeout());

        RestClient.Builder builder = RestClient.builder()
                .baseUrl(properties.getUrl())
                .requestInterceptor((request, body, execution) -> {
                    var uriBuilder = UriComponentsBuilder.fromUri(request.getURI());
                    uriBuilder.queryParam("site", properties.getSite());

                    if (properties.getKey() != null && !properties.getKey().isBlank()) {
                        uriBuilder.queryParam("key", properties.getKey());
                    }
                    if (properties.getAccessToken() != null
                            && !properties.getAccessToken().isBlank()) {
                        uriBuilder.queryParam("access_token", properties.getAccessToken());
                    }

                    request.getHeaders().setAccept(List.of(MediaType.APPLICATION_JSON));

                    var newRequest = new HttpRequestWrapper(request) {
                        @Override
                        public @NonNull URI getURI() {
                            return uriBuilder.build(true).toUri();
                        }
                    };

                    return execution.execute(newRequest, body);
                })
                .requestFactory(requestFactory);

        if (resilienceInterceptor != null) {
            builder.requestInterceptor(resilienceInterceptor);
        }

        return builder.build();
    }

    @Bean
    public StackoverflowApi stackoverflowApi(
            @Qualifier(STACKOVERFLOW_REST_HTTP_CLIENT_BEAN) RestClient stackOverflowRestClient) {
        HttpServiceProxyFactory proxyFactory = HttpServiceProxyFactory.builderFor(
                        RestClientAdapter.create(stackOverflowRestClient))
                .build();
        return proxyFactory.createClient(StackoverflowApi.class);
    }
}
