package backend.academy.linktracker.scrapper.handlers;

import java.time.Instant;
import java.util.Optional;

public interface LinkUpdateHandler {
    boolean supports(String url);

    Optional<Instant> checkUpdate(String url);
}
