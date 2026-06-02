package backend.academy.linktracker.bot.properties;

import jakarta.validation.constraints.Min;
import java.time.Duration;
import java.util.List;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.validator.constraints.time.DurationMin;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@ConfigurationProperties(prefix = "app.rate-limiting")
@Validated
@Getter
@Setter
@EqualsAndHashCode
@NoArgsConstructor
public class RateLimitingProperties {

    private boolean enabled = true;

    @Min(1)
    private long capacity = 100;

    @Min(1)
    private long refillTokens = 100;

    @DurationMin(seconds = 1)
    private Duration refillPeriod = Duration.ofMinutes(1);

    private List<String> excludedPaths = List.of("/actuator/**");
}
