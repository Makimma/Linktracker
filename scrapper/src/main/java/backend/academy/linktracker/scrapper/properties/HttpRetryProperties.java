package backend.academy.linktracker.scrapper.properties;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import java.time.Duration;
import java.time.temporal.ChronoUnit;
import java.util.List;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.validator.constraints.time.DurationMin;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.convert.DurationUnit;
import org.springframework.validation.annotation.Validated;

@ConfigurationProperties(prefix = "app.http-retry")
@Validated
@Getter
@Setter
@EqualsAndHashCode
@NoArgsConstructor
public class HttpRetryProperties {

    private boolean enabled = true;

    @Min(1)
    private int maxAttempts = 3;

    @DurationMin(millis = 1)
    @DurationUnit(ChronoUnit.MILLIS)
    private Duration waitDuration = Duration.ofMillis(500);

    @DecimalMin("1.0")
    private double backoffMultiplier = 2.0;

    @DurationMin(millis = 1)
    @DurationUnit(ChronoUnit.MILLIS)
    private Duration maxWaitDuration = Duration.ofSeconds(5);

    private List<Integer> retryableStatuses = List.of(500, 502, 503, 504);
}
