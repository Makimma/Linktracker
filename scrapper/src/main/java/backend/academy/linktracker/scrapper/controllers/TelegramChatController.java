package backend.academy.linktracker.scrapper.controllers;

import backend.academy.linktracker.scrapper.services.TelegramChatService;
import lombok.AllArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/tg-chat")
@AllArgsConstructor
public class TelegramChatController {

    private final TelegramChatService telegramChatService;

    @PostMapping("/{id}")
    public ResponseEntity<Void> createChat(@PathVariable Long id) {
        telegramChatService.save(id);
        return ResponseEntity.ok().build();
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteChat(@PathVariable Long id) {
        telegramChatService.delete(id);
        return ResponseEntity.ok().build();
    }
}
