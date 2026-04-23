package backend.academy.linktracker.bot.properties;

import jakarta.validation.constraints.NotEmpty;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Getter
@Setter
@Validated
@ConfigurationProperties(prefix = "app.kafka")
public class KafkaProperties {

    @NotEmpty
    private final String updateTopic = "link-updates";

    @NotEmpty
    private final String deadLetterTopic = "link-updates-dlt";
}
