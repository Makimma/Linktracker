package backend.academy.linktracker.scrapper.models;

import java.util.List;
import java.util.UUID;

public record UpdateNotification(UUID eventId, Long linkId, String url, String description, List<Long> chatIds) {

    public UpdateNotification(Long linkId, String url, String description, List<Long> chatIds) {
        this(UUID.randomUUID(), linkId, url, description, chatIds);
    }
}
