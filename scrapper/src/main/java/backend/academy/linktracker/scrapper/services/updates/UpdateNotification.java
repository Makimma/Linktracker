package backend.academy.linktracker.scrapper.services.updates;

import java.util.List;

public record UpdateNotification(Long linkId, String url, String description, List<Long> chatIds) {}
