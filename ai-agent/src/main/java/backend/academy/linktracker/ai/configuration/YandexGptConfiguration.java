package backend.academy.linktracker.ai.configuration;

import backend.academy.linktracker.ai.clients.yandex.YandexGptApi;
import backend.academy.linktracker.ai.properties.AiAgentProperties;
import java.io.IOException;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ResourceLoader;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.support.RestClientAdapter;
import org.springframework.web.service.invoker.HttpServiceProxyFactory;

@Configuration
public class YandexGptConfiguration {

    @Bean
    public RestClient yandexGptRestClient(AiAgentProperties properties) {
        AiAgentProperties.Summarization summarization = properties.getSummarization();
        HttpClient httpClient = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .connectTimeout(summarization.getConnectTimeout())
                .build();

        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(summarization.getReadTimeout());

        return RestClient.builder()
                .baseUrl(summarization.getApiUrl())
                .defaultHeader(HttpHeaders.AUTHORIZATION, "Api-Key " + summarization.getApiKey())
                .defaultHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                .defaultHeader(HttpHeaders.ACCEPT, MediaType.APPLICATION_JSON_VALUE)
                .requestFactory(requestFactory)
                .build();
    }

    @Bean
    public YandexGptApi yandexGptApi(RestClient yandexGptRestClient) {
        return HttpServiceProxyFactory.builderFor(RestClientAdapter.create(yandexGptRestClient))
                .build()
                .createClient(YandexGptApi.class);
    }

    @Bean
    public String summarizationSystemPrompt(AiAgentProperties properties, ResourceLoader resourceLoader)
            throws IOException {
        return resourceLoader
                .getResource(properties.getSummarization().getPromptResource())
                .getContentAsString(StandardCharsets.UTF_8);
    }
}
