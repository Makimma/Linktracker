package backend.academy.linktracker.scrapper.services;

import backend.academy.linktracker.scrapper.entities.Link;
import backend.academy.linktracker.scrapper.entities.Subscription;
import backend.academy.linktracker.scrapper.entities.SubscriptionKey;
import backend.academy.linktracker.scrapper.exceptions.AlreadyExistsException;
import backend.academy.linktracker.scrapper.exceptions.NotFoundException;
import backend.academy.linktracker.scrapper.repository.SubscriptionRepository;
import backend.academy.linktracker.scrapper.repository.TelegramChatRepository;
import java.time.Clock;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@AllArgsConstructor
public class SubscriptionService {

    private final Clock clock;
    private final LinkService linkService;
    private final TelegramChatRepository telegramChatRepository;
    private final SubscriptionRepository subscriptionRepository;

    public Subscription subscribe(Long chatId,
                                  String url,
                                  List<String> tags) {
        chatExistsChecker(chatId);

        // if link doesn't exist, create new one, otherwise get it from db
        Link link = linkService.findByUrl(url)
            .orElseGet(() -> linkService.save(new Link(url, clock.instant())));

        // if already subscribed, throw exception
        subscriptionRepository.findByChatIdAndLinkId(chatId, link.getId())
            .ifPresent(subscription -> {
                throw new AlreadyExistsException("Already subscribed to this link");
            });

        Subscription subscription = new Subscription();
        subscription.setKey(new SubscriptionKey(chatId, link.getId()));
        subscription.setTags(tags != null ? tags : List.of());

        return subscriptionRepository.save(subscription);
    }

    public Subscription unsubscribe(Long chatId, String url) {
        chatExistsChecker(chatId);

        Link link = linkService.getLink(url);

        Subscription subscription = subscriptionRepository.findByChatIdAndLinkId(chatId, link.getId())
            .orElseThrow(() -> new NotFoundException("Subscription not found"));
        subscriptionRepository.delete(subscription.getKey());

        if (!subscriptionRepository.existsByLinkId(link.getId())) {
            linkService.delete(link);
        }

        return subscription;
    }

    public List<Subscription> getSubscriptions(Long chatId) {
        chatExistsChecker(chatId);

        return subscriptionRepository.findByChatId(chatId);
    }

    public List<Subscription> getAllSubscriptions() {
        return subscriptionRepository.findAll();
    }

    public List<Subscription> getSubscriptionsByLinkId(Long linkId) {
        return subscriptionRepository.findByLinkId(linkId);
    }

    public void removeAllByChatId(Long chatId) {
        List<Subscription> removedSubscriptions = subscriptionRepository.deleteByChatId(chatId);
        Set<Long> affectedLinkIds = removedSubscriptions.stream()
            .map(subscription -> subscription.getKey().linkId())
            .collect(Collectors.toSet());

        for (Long linkId : affectedLinkIds) {
            if (!subscriptionRepository.existsByLinkId(linkId)) {
                linkService.delete(linkService.getLink(linkId));
            }
        }
    }

    private void chatExistsChecker(Long chatId) {
        if (!telegramChatRepository.existsById(chatId)) {
            throw new NotFoundException("Chat doesn't exist");
        }
    }
}
