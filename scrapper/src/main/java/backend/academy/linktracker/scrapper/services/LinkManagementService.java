package backend.academy.linktracker.scrapper.services;

import backend.academy.linktracker.scrapper.mappers.LinkResponseMapper;
import backend.academy.linktracker.scrapper.requests.AddLinkRequest;
import backend.academy.linktracker.scrapper.requests.RemoveLinkRequest;
import backend.academy.linktracker.scrapper.responses.common.LinkResponse;
import backend.academy.linktracker.scrapper.responses.common.ListLinksResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class LinkManagementService {

    private final LinkService linkService;
    private final LinkResponseMapper linkResponseMapper;
    private final SubscriptionService subscriptionService;

    public LinkResponse deleteLink(Long chatId, RemoveLinkRequest request) {
        var link = linkService.getLink(request.link());
        var subscription = subscriptionService.unsubscribe(chatId, request.link());
        return linkResponseMapper.toLinkResponse(subscription, link);
    }

    public LinkResponse addLink(Long chatId, AddLinkRequest request) {
        var subscription = subscriptionService.subscribe(chatId, request.link(), request.tags());
        return linkResponseMapper.toLinkResponse(subscription);
    }

    public ListLinksResponse getLinks(Long chatId) {
        var subscriptions = subscriptionService.getSubscriptions(chatId);
        return linkResponseMapper.toListLinksResponse(subscriptions);
    }
}
