package backend.academy.linktracker.bot.controllers.kafka;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import backend.academy.linktracker.bot.services.BotUpdatesService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

class LinkUpdateKafkaConsumerTest {

    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final BotUpdatesService botUpdatesService = Mockito.mock(BotUpdatesService.class);
    private final LinkUpdateKafkaConsumer consumer =
            new LinkUpdateKafkaConsumer(validator, objectMapper, botUpdatesService);

    @Test
    void consume_whenPayloadIsValid_thenDelegatesToBotUpdatesService() throws Exception {
        consumer.consume("""
                {
                  "id": 1,
                  "url": "https://example.com",
                  "description": "updated",
                  "tgChatIds": [10, 20]
                }
                """);

        verify(botUpdatesService).sendMessages(1L, "https://example.com", "updated", List.of(10L, 20L));
    }

    @Test
    void consume_whenPayloadIsMalformed_thenThrowsJsonProcessingExceptionAndSkipsService() {
        assertThatThrownBy(() -> consumer.consume("{ \"id\": 1, \"url\": }"))
                .isInstanceOf(JsonProcessingException.class);

        verifyNoInteractions(botUpdatesService);
    }

    @Test
    void consume_whenPayloadIsInvalid_thenThrowsConstraintViolationExceptionAndSkipsService() {
        assertThatThrownBy(() -> consumer.consume("""
                {
                  "id": 0,
                  "url": "example.com",
                  "description": "",
                  "tgChatIds": []
                }
                """))
                .isInstanceOf(ConstraintViolationException.class);

        verifyNoInteractions(botUpdatesService);
    }

    @Test
    void consume_whenBotUpdatesServiceFails_thenPropagatesException() {
        IllegalStateException cause = new IllegalStateException("boom");
        doThrow(cause)
                .when(botUpdatesService)
                .sendMessages(1L, "https://example.com", "updated", List.of(10L, 20L));

        assertThatThrownBy(() -> consumer.consume("""
                {
                  "id": 1,
                  "url": "https://example.com",
                  "description": "updated",
                  "tgChatIds": [10, 20]
                }
                """))
                .isSameAs(cause);

        verify(botUpdatesService).sendMessages(1L, "https://example.com", "updated", List.of(10L, 20L));
    }
}
