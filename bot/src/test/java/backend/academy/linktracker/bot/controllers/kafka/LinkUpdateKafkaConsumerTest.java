package backend.academy.linktracker.bot.controllers.kafka;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import backend.academy.linktracker.bot.services.BotUpdatesService;
import com.example.notification.ProcessedLinkUpdateEvent;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

class LinkUpdateKafkaConsumerTest {

    private static final UUID EVENT_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");

    private final Validator validator =
            Validation.buildDefaultValidatorFactory().getValidator();
    private final BotUpdatesService botUpdatesService = Mockito.mock(BotUpdatesService.class);
    private final LinkUpdateKafkaConsumer consumer = new LinkUpdateKafkaConsumer(validator, botUpdatesService);

    @Test
    void consume_whenPayloadIsValid_thenDelegatesToBotUpdatesService() {
        consumer.consume(new ProcessedLinkUpdateEvent(
                "11111111-1111-1111-1111-111111111111",
                1L,
                "https://example.com",
                "updated",
                "author",
                List.of(10L, 20L),
                "HIGH"));

        verify(botUpdatesService).sendMessages(EVENT_ID, 1L, "https://example.com", "updated", List.of(10L, 20L));
    }

    @Test
    void consume_whenTelegramChatIdIsNegative_thenDelegatesToBotUpdatesService() {
        consumer.consume(new ProcessedLinkUpdateEvent(
                "11111111-1111-1111-1111-111111111111",
                1L,
                "https://example.com",
                "updated",
                "author",
                List.of(-100L),
                "HIGH"));

        verify(botUpdatesService).sendMessages(EVENT_ID, 1L, "https://example.com", "updated", List.of(-100L));
    }

    @Test
    void consume_whenPayloadIsInvalid_thenThrowsConstraintViolationExceptionAndSkipsService() {
        assertThatThrownBy(() -> consumer.consume(new ProcessedLinkUpdateEvent(
                        "11111111-1111-1111-1111-111111111111", 0L, "example.com", "", "author", List.of(), "HIGH")))
                .isInstanceOf(ConstraintViolationException.class);

        verifyNoInteractions(botUpdatesService);
    }

    @Test
    void consume_whenBotUpdatesServiceFails_thenPropagatesException() {
        IllegalStateException cause = new IllegalStateException("boom");
        doThrow(cause)
                .when(botUpdatesService)
                .sendMessages(EVENT_ID, 1L, "https://example.com", "updated", List.of(10L, 20L));

        assertThatThrownBy(() -> consumer.consume(new ProcessedLinkUpdateEvent(
                        "11111111-1111-1111-1111-111111111111",
                        1L,
                        "https://example.com",
                        "updated",
                        "author",
                        List.of(10L, 20L),
                        "HIGH")))
                .isSameAs(cause);

        verify(botUpdatesService).sendMessages(EVENT_ID, 1L, "https://example.com", "updated", List.of(10L, 20L));
    }
}
