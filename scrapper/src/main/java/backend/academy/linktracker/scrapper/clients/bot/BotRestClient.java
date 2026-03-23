package backend.academy.linktracker.scrapper.clients.bot;

import backend.academy.linktracker.scrapper.requests.LinkUpdate;
import lombok.AllArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(
    prefix = "app.bot-client",
    name = "transport",
    havingValue = "rest",
    matchIfMissing = true)
@AllArgsConstructor
public class BotRestClient implements BotClient {

    private final BotRestApi botRestApi;

    @Override
    public void sendUpdate(LinkUpdate update) {
        botRestApi.sendNotifications(update);
    }
}
