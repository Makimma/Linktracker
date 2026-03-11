package backend.academy.linktracker.scrapper.scheduler;

import backend.academy.linktracker.scrapper.services.LinkUpdateProcessor;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@AllArgsConstructor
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
