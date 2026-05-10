package backend.academy.linktracker.scrapper.configurations;

import backend.academy.linktracker.scrapper.clients.bot.BotRestApi;
import backend.academy.linktracker.scrapper.properties.BotRestProperties;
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
public class BotRestConfiguration {

    private static final String BOT_REST_HTTP_CLIENT_BEAN = "botRestHttpClient";

    @Bean(BOT_REST_HTTP_CLIENT_BEAN)
    public RestClient botRestClient(BotRestProperties properties, HttpResilienceFactory resilienceFactory) {
        return buildBotRestClient(properties, resilienceFactory.interceptor("bot"));
    }

    public RestClient botRestClient(BotRestProperties properties) {
        return buildBotRestClient(properties, null);
    }

    public RestClient botRestClient(
            BotRestProperties properties, ResilientClientHttpRequestInterceptor resilienceInterceptor) {
        return buildBotRestClient(properties, resilienceInterceptor);
    }

    private RestClient buildBotRestClient(
            BotRestProperties properties, ResilientClientHttpRequestInterceptor resilienceInterceptor) {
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
    public BotRestApi botApi(@Qualifier(BOT_REST_HTTP_CLIENT_BEAN) RestClient botClient) {
        HttpServiceProxyFactory proxyFactory = HttpServiceProxyFactory.builderFor(RestClientAdapter.create(botClient))
                .build();
        return proxyFactory.createClient(BotRestApi.class);
    }
}
