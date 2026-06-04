package backend.academy.linktracker.bot.properties;

import java.time.Duration;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.validator.constraints.time.DurationMin;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Getter
@Setter
@Validated
@ConfigurationProperties(prefix = "app.notification-delivery")
public class NotificationDeliveryProperties {

    @DurationMin(seconds = 1)
    private Duration lockTtl = Duration.ofMinutes(1);
}
