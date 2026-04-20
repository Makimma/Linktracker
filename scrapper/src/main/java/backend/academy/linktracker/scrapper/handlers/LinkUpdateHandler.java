package backend.academy.linktracker.scrapper.handlers;

import backend.academy.linktracker.scrapper.entities.Link;
import backend.academy.linktracker.scrapper.models.DetectedUpdate;
import java.util.List;

public interface LinkUpdateHandler {
    boolean supports(String url);

    List<DetectedUpdate> checkUpdates(Link link);
}
