package backend.academy.linktracker.scrapper.mappers;

import backend.academy.linktracker.scrapper.entities.Link;
import backend.academy.linktracker.scrapper.entities.Subscription;
import backend.academy.linktracker.scrapper.responses.LinkResponse;
import backend.academy.linktracker.scrapper.responses.ListLinksResponse;
import backend.academy.linktracker.scrapper.services.LinkService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class LinkResponseMapper {

    private final LinkService linkService;

    public ListLinksResponse toListLinksResponse(List<Subscription> subscriptions) {
        List<LinkResponse> links =
                subscriptions.stream().map(this::toLinkResponse).toList();
        return new ListLinksResponse(links, links.size());
    }

    public LinkResponse toLinkResponse(Subscription subscription) {
        var key = subscription.getKey();
        var link = linkService.getLink(key.linkId());
        return toLinkResponse(subscription, link);
    }

    public LinkResponse toLinkResponse(Subscription subscription, Link link) {
        return new LinkResponse(link.getId(), link.getUrl(), subscription.getTags());
    }
}
