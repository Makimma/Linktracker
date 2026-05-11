package backend.academy.linktracker.bot.properties;

import java.time.Duration;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Getter
@Setter
@ConfigurationProperties(prefix = "app.notification-delivery")
public class NotificationDeliveryProperties {

    private Duration lockTtl = Duration.ofMinutes(1);
}
