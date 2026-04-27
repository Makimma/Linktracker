package backend.academy.linktracker.bot.controllers.rest;

import backend.academy.linktracker.bot.requests.LinkUpdate;
import backend.academy.linktracker.bot.services.BotUpdatesService;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RestController
@AllArgsConstructor
@RequestMapping("/updates")
public class BotUpdatesController {

    private final BotUpdatesService botUpdatesService;

    @PostMapping
    public ResponseEntity<Void> sendNotifications(@Valid @RequestBody LinkUpdate update) {
        log.atInfo()
                .addKeyValue("eventId", update.eventId())
                .addKeyValue("updateId", update.id())
                .addKeyValue("url", update.url())
                .addKeyValue("tgChatIdsCount", update.tgChatIds().size())
                .log("Received bot update notification request");

        botUpdatesService.sendMessages(
                update.eventId(), update.id(), update.url(), update.description(), update.tgChatIds());

        log.atInfo()
                .addKeyValue("eventId", update.eventId())
                .addKeyValue("updateId", update.id())
                .addKeyValue("tgChatIdsCount", update.tgChatIds().size())
                .log("Sent bot update notifications");
        return ResponseEntity.ok().build();
    }
}
