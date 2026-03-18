package backend.academy.linktracker.scrapper.controllers.rest;

import backend.academy.linktracker.scrapper.services.TelegramChatManagementService;
import backend.academy.linktracker.scrapper.responses.ChatExistsResponse;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RestController
@RequestMapping("/tg-chat")
@AllArgsConstructor
public class TelegramChatController {

    private final TelegramChatManagementService telegramChatManagementService;

    @PostMapping("/{id}")
    public ResponseEntity<Void> createChat(@PathVariable Long id) {
        log.atInfo()
                .addKeyValue("chatId", id)
                .log("Received create telegram chat request");

        telegramChatManagementService.createChat(id);

        log.atInfo()
                .addKeyValue("chatId", id)
                .log("Completed create telegram chat request");
        return ResponseEntity.ok().build();
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteChat(@PathVariable Long id) {
        log.atInfo()
                .addKeyValue("chatId", id)
                .log("Received delete telegram chat request");

        telegramChatManagementService.deleteChat(id);

        log.atInfo()
                .addKeyValue("chatId", id)
                .log("Completed delete telegram chat request");
        return ResponseEntity.ok().build();
    }

    @GetMapping("/{id}/exists")
    public ResponseEntity<ChatExistsResponse> chatExists(@PathVariable Long id) {
        log.atInfo()
                .addKeyValue("chatId", id)
                .log("Received chat exists request");

        ChatExistsResponse response = new ChatExistsResponse(telegramChatManagementService.chatExists(id));

        log.atInfo()
                .addKeyValue("chatId", id)
                .addKeyValue("exists", response.exists())
                .log("Completed chat exists request");

        return ResponseEntity.ok(response);
    }
}
