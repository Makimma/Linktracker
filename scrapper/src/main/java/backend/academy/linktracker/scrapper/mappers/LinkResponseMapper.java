package backend.academy.linktracker.scrapper.mappers;

import backend.academy.linktracker.scrapper.entities.Link;
import backend.academy.linktracker.scrapper.entities.Subscription;
import backend.academy.linktracker.scrapper.entities.Tag;
import backend.academy.linktracker.scrapper.responses.common.LinkResponse;
import backend.academy.linktracker.scrapper.responses.common.ListLinksResponse;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class LinkResponseMapper {

    public ListLinksResponse toListLinksResponse(List<Subscription> subscriptions) {
        List<LinkResponse> links =
                subscriptions.stream().map(this::toLinkResponse).toList();
        return new ListLinksResponse(links, links.size());
    }

    public LinkResponse toLinkResponse(Subscription subscription) {
        var link = subscription.getLink();
        return toLinkResponse(subscription, link);
    }

    public LinkResponse toLinkResponse(Subscription subscription, Link link) {
        List<String> tags = subscription.getTags().stream().map(Tag::getName).toList();
        return new LinkResponse(link.getId(), link.getUrl(), tags);
    }
}
