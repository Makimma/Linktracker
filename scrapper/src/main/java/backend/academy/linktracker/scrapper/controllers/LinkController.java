package backend.academy.linktracker.scrapper.controllers;

import backend.academy.linktracker.scrapper.mappers.LinkResponseMapper;
import backend.academy.linktracker.scrapper.requests.AddLinkRequest;
import backend.academy.linktracker.scrapper.requests.RemoveLinkRequest;
import backend.academy.linktracker.scrapper.responses.LinkResponse;
import backend.academy.linktracker.scrapper.responses.ListLinksResponse;
import backend.academy.linktracker.scrapper.services.LinkService;
import backend.academy.linktracker.scrapper.services.SubscriptionService;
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

    private final LinkService linkService;
    private final LinkResponseMapper linkResponseMapper;
    private final SubscriptionService subscriptionService;

    @GetMapping
    public ResponseEntity<ListLinksResponse> getLinks(@RequestHeader("Tg-Chat-Id") Long chatId) {
        var subscriptions = subscriptionService.getSubscriptions(chatId);
        return ResponseEntity.ok(linkResponseMapper.toListLinksResponse(subscriptions));
    }

    @PostMapping
    public ResponseEntity<LinkResponse> create(@RequestHeader("Tg-Chat-Id") Long chatId,
                                               @Valid @RequestBody AddLinkRequest request) {
        var subscription = subscriptionService.subscribe(chatId, request.link(), request.tags());
        return ResponseEntity.ok(linkResponseMapper.toLinkResponse(subscription));
    }

    @DeleteMapping
    public ResponseEntity<LinkResponse> delete(@RequestHeader("Tg-Chat-Id") Long chatId,
                                               @Valid @RequestBody RemoveLinkRequest request) {
        var link = linkService.getLink(request.link());
        var subscription = subscriptionService.unsubscribe(chatId, request.link());
        return ResponseEntity.ok(linkResponseMapper.toLinkResponse(subscription, link));
    }
}
