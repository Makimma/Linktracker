package backend.academy.linktracker.bot.controllers.kafka;

import backend.academy.linktracker.bot.requests.LinkUpdate;
import backend.academy.linktracker.bot.services.BotUpdatesService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class LinkUpdateKafkaConsumer {

    private final Validator validator;
    private final ObjectMapper objectMapper;
    private final BotUpdatesService botUpdatesService;

    @KafkaListener(topics = "#{@kafkaProperties.updateTopic}")
    public void consume(String payload) throws JsonProcessingException {
        LinkUpdate update = objectMapper.readValue(payload, LinkUpdate.class);

        var violations = validator.validate(update);
        if (!violations.isEmpty()) {
            throw new ConstraintViolationException(violations);
        }

        log.atInfo()
            .addKeyValue("updateId", update.id())
            .addKeyValue("url", update.url())
            .addKeyValue("tgChatIdsCount",
                update.tgChatIds().size())
            .log("Received Kafka bot update notification");

        botUpdatesService.sendMessages(update.id(), update.url(), update.description(), update.tgChatIds());
    }
}
