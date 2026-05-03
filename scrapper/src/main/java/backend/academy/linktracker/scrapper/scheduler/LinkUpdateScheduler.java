package backend.academy.linktracker.scrapper.scheduler;

import backend.academy.linktracker.scrapper.services.updates.LinkUpdateProcessor;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "app.scheduler", name = "enabled", havingValue = "true", matchIfMissing = true)
public class LinkUpdateScheduler {

    private final LinkUpdateProcessor linkUpdateProcessor;

    @Scheduled(fixedDelayString = "#{@schedulerProperties.delay.toMillis()}")
    public void checkUpdates() {
        try {
            linkUpdateProcessor.process();
        } catch (Exception ex) {
            log.atError()
                    .addKeyValue("task", "link-update-check")
                    .addKeyValue("errorMessage", ex.getMessage())
                    .setCause(ex)
                    .log("Scheduled link update check failed");
        }
    }
}
