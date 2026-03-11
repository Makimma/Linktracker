package backend.academy.linktracker.bot.controllers;

import backend.academy.linktracker.bot.clients.TelegramClient;
import backend.academy.linktracker.bot.requests.LinkUpdate;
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

    private final TelegramClient telegramClient;

    @PostMapping
    public ResponseEntity<Void> sendNotifications(@Valid @RequestBody LinkUpdate update) {
        for (Long id : update.telegramChatIds()) {
            telegramClient.sendMessage(id, "Обновление: " + update.url() + " " + update.description());
        }
        return ResponseEntity.ok().build();
    }
}
