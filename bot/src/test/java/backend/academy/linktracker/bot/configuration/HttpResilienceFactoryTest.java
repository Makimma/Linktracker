package backend.academy.linktracker.bot.configuration;

import static org.assertj.core.api.Assertions.assertThat;

import backend.academy.linktracker.bot.properties.HttpCircuitBreakerProperties;
import backend.academy.linktracker.bot.properties.HttpRetryProperties;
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

        factory.interceptor("scrapper");
        factory.interceptor("other-service");

        CircuitBreaker scrapperCircuitBreaker = circuitBreakerRegistry.circuitBreaker("scrapper");
        CircuitBreaker otherCircuitBreaker = circuitBreakerRegistry.circuitBreaker("other-service");

        scrapperCircuitBreaker.transitionToOpenState();

        assertThat(scrapperCircuitBreaker).isNotSameAs(otherCircuitBreaker);
        assertThat(scrapperCircuitBreaker.getState()).isEqualTo(CircuitBreaker.State.OPEN);
        assertThat(otherCircuitBreaker.getState()).isEqualTo(CircuitBreaker.State.CLOSED);
        assertThat(retryRegistry.retry("scrapper")).isNotSameAs(retryRegistry.retry("other-service"));
    }
}
