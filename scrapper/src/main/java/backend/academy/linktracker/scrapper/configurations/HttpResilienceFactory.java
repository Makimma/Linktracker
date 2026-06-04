package backend.academy.linktracker.scrapper.configurations;

import backend.academy.linktracker.scrapper.properties.HttpCircuitBreakerProperties;
import backend.academy.linktracker.scrapper.properties.HttpRetryProperties;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import io.github.resilience4j.retry.RetryRegistry;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class HttpResilienceFactory {

    private final RetryRegistry externalHttpRetryRegistry;
    private final CircuitBreakerRegistry externalHttpCircuitBreakerRegistry;
    private final HttpRetryProperties retryProperties;
    private final HttpCircuitBreakerProperties circuitBreakerProperties;

    public ResilientClientHttpRequestInterceptor interceptor(String serviceName) {
        return new ResilientClientHttpRequestInterceptor(
                externalHttpRetryRegistry.retry(serviceName),
                externalHttpCircuitBreakerRegistry.circuitBreaker(serviceName),
                retryProperties.isEnabled(),
                circuitBreakerProperties.isEnabled());
    }
}
