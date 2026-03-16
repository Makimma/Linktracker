package backend.academy.linktracker.bot.controllers;

import backend.academy.linktracker.bot.requests.LinkUpdate;
import backend.academy.linktracker.bot.services.BotUpdatesService;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@AllArgsConstructor
@RequestMapping("/updates")
public class BotUpdatesController {

    private final BotUpdatesService botUpdatesService;

    @PostMapping
    public ResponseEntity<Void> sendNotifications(@Valid @RequestBody LinkUpdate update) {
        botUpdatesService.sendMessages(update.id(), update.url(), update.description(), update.tgChatIds());
        return ResponseEntity.ok().build();
    }
}
