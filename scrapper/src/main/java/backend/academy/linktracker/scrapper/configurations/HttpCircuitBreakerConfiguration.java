package backend.academy.linktracker.scrapper.configurations;

import backend.academy.linktracker.scrapper.properties.HttpCircuitBreakerProperties;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import java.io.IOException;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.ClientHttpResponse;

@Configuration
public class HttpCircuitBreakerConfiguration {

    @Bean
    public CircuitBreakerRegistry externalHttpCircuitBreakerRegistry(HttpCircuitBreakerProperties properties) {
        return CircuitBreakerRegistry.of(circuitBreakerConfig(properties));
    }

    public CircuitBreaker externalHttpCircuitBreaker(HttpCircuitBreakerProperties properties) {
        return externalHttpCircuitBreakerRegistry(properties).circuitBreaker("external-http");
    }

    private CircuitBreakerConfig circuitBreakerConfig(HttpCircuitBreakerProperties properties) {
        return CircuitBreakerConfig.custom()
                .slidingWindowSize(properties.getSlidingWindowSize())
                .minimumNumberOfCalls(properties.getMinimumRequiredCalls())
                .failureRateThreshold(properties.getFailureRateThreshold())
                .permittedNumberOfCallsInHalfOpenState(properties.getPermittedCallsInHalfOpenState())
                .waitDurationInOpenState(properties.getWaitDurationInOpenState())
                .slidingWindowType(CircuitBreakerConfig.SlidingWindowType.COUNT_BASED)
                .recordException(IOException.class::isInstance)
                .recordResult(this::isServerErrorResponse)
                .build();
    }

    private boolean isServerErrorResponse(Object result) {
        if (!(result instanceof ClientHttpResponse response)) {
            return false;
        }

        try {
            return response.getStatusCode().is5xxServerError();
        } catch (IOException ignored) {
            return true;
        }
    }
}
