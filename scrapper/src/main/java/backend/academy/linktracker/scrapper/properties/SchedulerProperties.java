package backend.academy.linktracker.scrapper.properties;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.time.Duration;
import java.time.temporal.ChronoUnit;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.validator.constraints.time.DurationMin;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.convert.DurationUnit;
import org.springframework.stereotype.Component;
import org.springframework.validation.annotation.Validated;

@Component
@ConfigurationProperties(prefix = "app.scheduler")
@Validated
@Getter
@Setter
@EqualsAndHashCode
@NoArgsConstructor
public class SchedulerProperties {

    @NotNull
    @DurationMin(seconds = 1)
    @DurationUnit(ChronoUnit.SECONDS)
    private Duration delay = Duration.ofMinutes(1);

    @Min(50)
    @Max(500)
    private int linkBatchSize = 500;

    @Min(50)
    @Max(500)
    private int chatBatchSize = 500;

    @Min(1)
    @Max(100)
    private int githubIssuesPageSize = 100;

    @Min(1)
    @Max(100)
    private int stackoverflowPageSize = 100;

    @Min(1)
    private int previewLimit = 200;

    @Min(1)
    private int threadCount = 4;
}
