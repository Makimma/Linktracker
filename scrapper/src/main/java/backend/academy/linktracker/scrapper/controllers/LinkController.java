package backend.academy.linktracker.scrapper.controllers;

import backend.academy.linktracker.scrapper.requests.AddLinkRequest;
import backend.academy.linktracker.scrapper.requests.RemoveLinkRequest;
import backend.academy.linktracker.scrapper.responses.LinkResponse;
import backend.academy.linktracker.scrapper.responses.ListLinksResponse;
import backend.academy.linktracker.scrapper.services.LinkManagementService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/links")
public class LinkController {

    private final LinkManagementService linkManagementService;

    @GetMapping
    public ResponseEntity<ListLinksResponse> getLinks(@RequestHeader("Tg-Chat-Id") Long chatId) {
        return ResponseEntity.ok(linkManagementService.getLinks(chatId));
    }

    @PostMapping
    public ResponseEntity<LinkResponse> create(
            @RequestHeader("Tg-Chat-Id") Long chatId, @Valid @RequestBody AddLinkRequest request) {
        return ResponseEntity.ok(linkManagementService.addLink(chatId, request));
    }

    @DeleteMapping
    public ResponseEntity<LinkResponse> delete(
            @RequestHeader("Tg-Chat-Id") Long chatId, @Valid @RequestBody RemoveLinkRequest request) {
        return ResponseEntity.ok(linkManagementService.deleteLink(chatId, request));
    }
}
