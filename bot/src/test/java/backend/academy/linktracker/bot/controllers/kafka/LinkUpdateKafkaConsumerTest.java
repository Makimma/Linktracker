package backend.academy.linktracker.bot.controllers.kafka;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import backend.academy.linktracker.bot.services.BotUpdatesService;
import com.example.notification.LinkUpdateEvent;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

class LinkUpdateKafkaConsumerTest {

    private final Validator validator =
            Validation.buildDefaultValidatorFactory().getValidator();
    private final BotUpdatesService botUpdatesService = Mockito.mock(BotUpdatesService.class);
    private final LinkUpdateKafkaConsumer consumer = new LinkUpdateKafkaConsumer(validator, botUpdatesService);

    @Test
    void consume_whenPayloadIsValid_thenDelegatesToBotUpdatesService() {
        consumer.consume(new LinkUpdateEvent(1L, "https://example.com", "updated", List.of(10L, 20L)));

        verify(botUpdatesService).sendMessages(1L, "https://example.com", "updated", List.of(10L, 20L));
    }

    @Test
    void consume_whenPayloadIsInvalid_thenThrowsConstraintViolationExceptionAndSkipsService() {
        assertThatThrownBy(() -> consumer.consume(new LinkUpdateEvent(0L, "example.com", "", List.of())))
                .isInstanceOf(ConstraintViolationException.class);

        verifyNoInteractions(botUpdatesService);
    }

    @Test
    void consume_whenBotUpdatesServiceFails_thenPropagatesException() {
        IllegalStateException cause = new IllegalStateException("boom");
        doThrow(cause).when(botUpdatesService).sendMessages(1L, "https://example.com", "updated", List.of(10L, 20L));

        assertThatThrownBy(() ->
                        consumer.consume(new LinkUpdateEvent(1L, "https://example.com", "updated", List.of(10L, 20L))))
                .isSameAs(cause);

        verify(botUpdatesService).sendMessages(1L, "https://example.com", "updated", List.of(10L, 20L));
    }
}
