package backend.academy.linktracker.bot.configuration;

import backend.academy.linktracker.bot.properties.HttpRetryProperties;
import io.github.resilience4j.retry.Retry;
import io.github.resilience4j.retry.RetryConfig;
import java.io.IOException;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.ClientHttpResponse;

@Configuration
public class HttpRetryConfiguration {

    @Bean
    public Retry externalHttpRetry(HttpRetryProperties properties) {
        RetryConfig config = RetryConfig.<ClientHttpResponse>custom()
                .maxAttempts(properties.getMaxAttempts())
                .waitDuration(properties.getWaitDuration())
                .retryOnResult(response -> isRetryableStatus(response, properties))
                .consumeResultBeforeRetryAttempt((attempt, response) -> response.close())
                .retryOnException(IOException.class::isInstance)
                .build();

        return Retry.of("external-http", config);
    }

    @Bean
    public RetryingClientHttpRequestInterceptor retryingClientHttpRequestInterceptor(
            Retry externalHttpRetry, HttpRetryProperties properties) {
        return new RetryingClientHttpRequestInterceptor(externalHttpRetry, properties.isEnabled());
    }

    private boolean isRetryableStatus(ClientHttpResponse response, HttpRetryProperties properties) {
        try {
            return properties
                    .getRetryableStatuses()
                    .contains(response.getStatusCode().value());
        } catch (IOException ignored) {
            return false;
        }
    }
}
