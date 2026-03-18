package backend.academy.linktracker.bot.properties;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Getter
@Setter
@ConfigurationProperties(prefix = "app.scrapper-client")
public class ScrapperClientProperties {

    private Transport transport = Transport.REST;

    public enum Transport {
        REST,
        GRPC
    }
}
