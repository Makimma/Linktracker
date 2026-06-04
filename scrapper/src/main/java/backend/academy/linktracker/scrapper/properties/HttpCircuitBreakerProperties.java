package backend.academy.linktracker.scrapper.properties;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.time.Duration;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.validator.constraints.time.DurationMin;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Getter
@Setter
@Validated
@ConfigurationProperties(prefix = "app.circuit-breaker")
public class HttpCircuitBreakerProperties {

    boolean enabled = true;

    @Min(1)
    int slidingWindowSize = 10;

    @Min(1)
    int minimumRequiredCalls = 5;

    @Min(1)
    @Max(100)
    int failureRateThreshold = 100;

    @Min(1)
    int permittedCallsInHalfOpenState = 5;

    @DurationMin(seconds = 1)
    Duration waitDurationInOpenState = Duration.ofSeconds(1);
}
