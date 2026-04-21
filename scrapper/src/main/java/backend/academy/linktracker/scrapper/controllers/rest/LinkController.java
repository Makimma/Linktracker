package backend.academy.linktracker.scrapper.controllers.rest;

import backend.academy.linktracker.scrapper.requests.AddLinkRequest;
import backend.academy.linktracker.scrapper.requests.RemoveLinkRequest;
import backend.academy.linktracker.scrapper.responses.common.LinkResponse;
import backend.academy.linktracker.scrapper.responses.common.ListLinksResponse;
import backend.academy.linktracker.scrapper.services.LinkManagementService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/links")
public class LinkController {

    private final LinkManagementService linkManagementService;

    @GetMapping
    public ResponseEntity<ListLinksResponse> getLinks(@RequestHeader("Tg-Chat-Id") Long chatId) {
        log.atInfo().addKeyValue("chatId", chatId).log("Received get links request");

        ListLinksResponse response = linkManagementService.getLinks(chatId);

        log.atInfo()
                .addKeyValue("chatId", chatId)
                .addKeyValue("linksCount", response.size())
                .log("Completed get links request");
        return ResponseEntity.ok(response);
    }

    @PostMapping
    public ResponseEntity<LinkResponse> create(
            @RequestHeader("Tg-Chat-Id") Long chatId, @Valid @RequestBody AddLinkRequest request) {
        log.atInfo()
                .addKeyValue("chatId", chatId)
                .addKeyValue("link", request.link())
                .addKeyValue(
                        "tagsCount", request.tags() == null ? 0 : request.tags().size())
                .log("Received add link request");

        LinkResponse response = linkManagementService.addLink(chatId, request);

        log.atInfo()
                .addKeyValue("chatId", chatId)
                .addKeyValue("link", request.link())
                .log("Completed add link request");
        return ResponseEntity.ok(response);
    }

    @DeleteMapping
    public ResponseEntity<LinkResponse> delete(
            @RequestHeader("Tg-Chat-Id") Long chatId, @Valid @RequestBody RemoveLinkRequest request) {
        log.atInfo()
                .addKeyValue("chatId", chatId)
                .addKeyValue("link", request.link())
                .log("Received delete link request");

        LinkResponse response = linkManagementService.deleteLink(chatId, request);

        log.atInfo()
                .addKeyValue("chatId", chatId)
                .addKeyValue("link", request.link())
                .log("Completed delete link request");
        return ResponseEntity.ok(response);
    }
}
