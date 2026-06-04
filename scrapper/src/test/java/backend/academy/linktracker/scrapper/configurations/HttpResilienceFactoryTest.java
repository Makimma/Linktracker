package backend.academy.linktracker.scrapper.configurations;

import static org.assertj.core.api.Assertions.assertThat;

import backend.academy.linktracker.scrapper.properties.HttpCircuitBreakerProperties;
import backend.academy.linktracker.scrapper.properties.HttpRetryProperties;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import io.github.resilience4j.retry.RetryRegistry;
import org.junit.jupiter.api.Test;

class HttpResilienceFactoryTest {

    @Test
    void interceptor_whenCreatedForDifferentServices_thenUsesIndependentCircuitBreakers() {
        RetryRegistry retryRegistry = new HttpRetryConfiguration().externalHttpRetryRegistry(new HttpRetryProperties());
        CircuitBreakerRegistry circuitBreakerRegistry = new HttpCircuitBreakerConfiguration()
                .externalHttpCircuitBreakerRegistry(new HttpCircuitBreakerProperties());
        HttpResilienceFactory factory = new HttpResilienceFactory(
                retryRegistry, circuitBreakerRegistry, new HttpRetryProperties(), new HttpCircuitBreakerProperties());

        factory.interceptor("github");
        factory.interceptor("stackoverflow");

        CircuitBreaker githubCircuitBreaker = circuitBreakerRegistry.circuitBreaker("github");
        CircuitBreaker stackoverflowCircuitBreaker = circuitBreakerRegistry.circuitBreaker("stackoverflow");

        githubCircuitBreaker.transitionToOpenState();

        assertThat(githubCircuitBreaker).isNotSameAs(stackoverflowCircuitBreaker);
        assertThat(githubCircuitBreaker.getState()).isEqualTo(CircuitBreaker.State.OPEN);
        assertThat(stackoverflowCircuitBreaker.getState()).isEqualTo(CircuitBreaker.State.CLOSED);
        assertThat(retryRegistry.retry("github")).isNotSameAs(retryRegistry.retry("stackoverflow"));
    }
}
