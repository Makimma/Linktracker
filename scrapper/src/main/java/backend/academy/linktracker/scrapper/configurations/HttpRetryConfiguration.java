package backend.academy.linktracker.scrapper.configurations;

import backend.academy.linktracker.scrapper.properties.HttpRetryProperties;
import io.github.resilience4j.retry.Retry;
import io.github.resilience4j.retry.RetryConfig;
import io.github.resilience4j.retry.RetryRegistry;
import java.io.IOException;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.ClientHttpResponse;

@Configuration
public class HttpRetryConfiguration {

    @Bean
    public RetryRegistry externalHttpRetryRegistry(HttpRetryProperties properties) {
        return RetryRegistry.of(retryConfig(properties));
    }

    public Retry externalHttpRetry(HttpRetryProperties properties) {
        return externalHttpRetryRegistry(properties).retry("external-http");
    }

    private RetryConfig retryConfig(HttpRetryProperties properties) {
        return RetryConfig.<ClientHttpResponse>custom()
                .maxAttempts(properties.getMaxAttempts())
                .intervalFunction(attempt -> retryWaitDurationMillis(attempt, properties))
                .retryOnResult(response -> isRetryableStatus(response, properties))
                .consumeResultBeforeRetryAttempt((attempt, response) -> response.close())
                .retryOnException(IOException.class::isInstance)
                .build();
    }

    private long retryWaitDurationMillis(int attempt, HttpRetryProperties properties) {
        double waitDuration =
                properties.getWaitDuration().toMillis() * Math.pow(properties.getBackoffMultiplier(), attempt - 1);
        return Math.min(properties.getMaxWaitDuration().toMillis(), Math.round(waitDuration));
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
