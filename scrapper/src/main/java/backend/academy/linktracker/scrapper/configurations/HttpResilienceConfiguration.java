package backend.academy.linktracker.scrapper.configurations;

import backend.academy.linktracker.scrapper.properties.HttpCircuitBreakerProperties;
import backend.academy.linktracker.scrapper.properties.HttpRetryProperties;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.retry.Retry;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class HttpResilienceConfiguration {

    @Bean
    public ResilientClientHttpRequestInterceptor resilientClientHttpRequestInterceptor(
            Retry externalHttpRetry,
            CircuitBreaker externalHttpCircuitBreaker,
            HttpRetryProperties retryProperties,
            HttpCircuitBreakerProperties circuitBreakerProperties) {
        return new ResilientClientHttpRequestInterceptor(
                externalHttpRetry,
                externalHttpCircuitBreaker,
                retryProperties.isEnabled(),
                circuitBreakerProperties.isEnabled());
    }

    public ResilientClientHttpRequestInterceptor resilientClientHttpRequestInterceptor(
            Retry externalHttpRetry, HttpRetryProperties retryProperties) {
        return new ResilientClientHttpRequestInterceptor(externalHttpRetry, retryProperties.isEnabled());
    }
}
