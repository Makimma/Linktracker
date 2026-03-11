package backend.academy.linktracker.scrapper.properties;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@ConfigurationProperties(prefix = "app.bot-grpc")
@Validated
@Getter
@Setter
@EqualsAndHashCode
@NoArgsConstructor
public class BotGrpcProperties {

    @NotBlank
    private String host = "localhost";

    @Min(1)
    @Max(65535)
    private int port = 9090;
}
