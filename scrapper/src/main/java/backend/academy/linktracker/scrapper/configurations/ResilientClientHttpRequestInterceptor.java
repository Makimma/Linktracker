package backend.academy.linktracker.scrapper.configurations;

import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.core.functions.CheckedSupplier;
import io.github.resilience4j.retry.Retry;
import java.io.IOException;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpRequest;
import org.springframework.http.client.ClientHttpRequestExecution;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.http.client.ClientHttpResponse;

@RequiredArgsConstructor
public class ResilientClientHttpRequestInterceptor implements ClientHttpRequestInterceptor {

    private final Retry retry;
    private final CircuitBreaker circuitBreaker;
    private final boolean retryEnabled;
    private final boolean circuitBreakerEnabled;

    public ResilientClientHttpRequestInterceptor(Retry retry, boolean retryEnabled) {
        this(retry, CircuitBreaker.ofDefaults("external-http-disabled"), retryEnabled, false);
    }

    @Override
    public ClientHttpResponse intercept(HttpRequest request, byte[] body, ClientHttpRequestExecution execution)
            throws IOException {
        CheckedSupplier<ClientHttpResponse> resilientRequest = () -> execution.execute(request, body);

        if (retryEnabled) {
            resilientRequest = Retry.decorateCheckedSupplier(retry, resilientRequest);
        }

        if (circuitBreakerEnabled) {
            resilientRequest = CircuitBreaker.decorateCheckedSupplier(circuitBreaker, resilientRequest);
        }

        try {
            return resilientRequest.get();
        } catch (IOException ex) {
            throw ex;
        } catch (RuntimeException ex) {
            throw ex;
        } catch (Throwable ex) {
            throw new IOException("HTTP resilience execution failed", ex);
        }
    }
}
