package backend.academy.linktracker.scrapper.configurations;

import io.github.resilience4j.core.functions.CheckedSupplier;
import io.github.resilience4j.retry.Retry;
import java.io.IOException;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpRequest;
import org.springframework.http.client.ClientHttpRequestExecution;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.http.client.ClientHttpResponse;

@RequiredArgsConstructor
public class RetryingClientHttpRequestInterceptor implements ClientHttpRequestInterceptor {

    private final Retry retry;
    private final boolean enabled;

    @Override
    public ClientHttpResponse intercept(HttpRequest request, byte[] body, ClientHttpRequestExecution execution)
            throws IOException {
        if (!enabled) {
            return execution.execute(request, body);
        }

        CheckedSupplier<ClientHttpResponse> retryableRequest =
                Retry.decorateCheckedSupplier(retry, () -> execution.execute(request, body));

        try {
            return retryableRequest.get();
        } catch (IOException ex) {
            throw ex;
        } catch (RuntimeException ex) {
            throw ex;
        } catch (Throwable ex) {
            throw new IOException("HTTP retry execution failed", ex);
        }
    }
}
