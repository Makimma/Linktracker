package backend.academy.linktracker.ai.properties;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Positive;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;
import org.springframework.validation.annotation.Validated;

@Getter
@Setter
@Validated
@Component
@ConfigurationProperties(prefix = "app.kafka")
public class KafkaProperties {

    @NotEmpty
    private String rawTopic = "link.raw-updates";

    @NotEmpty
    private String processedTopic = "link.processed-updates";

    @Positive
    private int maxAttempts = 3;

    @Positive
    private long retryBackoffMs = 1000;

    private RetryTopic retryTopic = new RetryTopic();

    @Getter
    @Setter
    public static class RetryTopic {

        private boolean autoCreate = true;

        @Positive
        private int partitions = 3;

        @Positive
        private short replicationFactor = 3;
    }
}
