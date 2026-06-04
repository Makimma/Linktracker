package backend.academy.linktracker.scrapper.properties;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.time.Duration;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.validator.constraints.time.DurationMin;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;
import org.springframework.validation.annotation.Validated;

@Component
@Getter
@Setter
@Validated
@ConfigurationProperties(prefix = "app.outbox")
public class OutboxProperties {

    @Min(1)
    @Max(500)
    private int batchSize = 50;

    @NotNull
    @DurationMin(seconds = 1)
    private Duration pollInterval = Duration.ofSeconds(5);

    @Min(1)
    private int maxAttempts = 5;

    @NotNull
    @DurationMin(seconds = 1)
    private Duration retryDelay = Duration.ofSeconds(10);

    @NotNull
    @DurationMin(seconds = 1)
    private Duration lockTtl = Duration.ofMinutes(1);
}
