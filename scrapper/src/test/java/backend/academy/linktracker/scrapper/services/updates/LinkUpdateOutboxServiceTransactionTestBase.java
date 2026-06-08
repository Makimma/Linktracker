package backend.academy.linktracker.scrapper.services.updates;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import backend.academy.linktracker.scrapper.entities.Link;
import backend.academy.linktracker.scrapper.entities.OutboxMessage;
import backend.academy.linktracker.scrapper.models.UpdateNotification;
import backend.academy.linktracker.scrapper.repository.IntegrationRepositoryTestBase;
import backend.academy.linktracker.scrapper.repository.LinkRepository;
import backend.academy.linktracker.scrapper.repository.OutboxMessageRepository;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

public abstract class LinkUpdateOutboxServiceTransactionTestBase extends IntegrationRepositoryTestBase {

    private static final Instant OLD_UPDATED_AT = Instant.parse("2026-03-10T10:00:00Z");
    private static final Instant NEW_UPDATED_AT = Instant.parse("2026-03-10T12:00:00Z");

    @Autowired
    protected LinkRepository linkRepository;

    @Autowired
    protected LinkUpdateOutboxService linkUpdateOutboxService;

    @MockitoBean
    protected OutboxMessageRepository outboxMessageRepository;

    @Test
    void saveLinkUpdateAndOutboxMessage_whenOutboxSaveFails_thenRollsBackLinkUpdate() {
        Link link = linkRepository.save(new Link("https://example.com", OLD_UPDATED_AT));
        UpdateNotification notification =
                new UpdateNotification(UUID.randomUUID(), link.getId(), link.getUrl(), "updated", null, List.of(1L));
        when(outboxMessageRepository.save(any(OutboxMessage.class)))
                .thenThrow(new IllegalStateException("outbox save failed"));

        assertThatThrownBy(() ->
                        linkUpdateOutboxService.saveLinkUpdateAndOutboxMessage(link, NEW_UPDATED_AT, notification))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("outbox save failed");

        assertThat(linkRepository.findById(link.getId()))
                .isPresent()
                .get()
                .extracting(Link::getLastUpdatedAt)
                .isEqualTo(OLD_UPDATED_AT);
    }
}
