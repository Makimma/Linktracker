package backend.academy.linktracker.scrapper.properties;

import java.time.Duration;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.validator.constraints.time.DurationMin;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Setter
@Getter
@Validated
@ConfigurationProperties(prefix = "app.links-cache")
public class LinksCacheProperties {
    @DurationMin(seconds = 1)
    private Duration ttl = Duration.ofMinutes(5);

    private ClientSide clientSide = new ClientSide();

    @Getter
    @Setter
    public static class ClientSide {
        private boolean enabled = false;
        private int maxSize = 10000;
    }
}
