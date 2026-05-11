package backend.academy.linktracker.scrapper.clients.bot;

import backend.academy.linktracker.grpc.bot.BotServiceGrpc;
import backend.academy.linktracker.scrapper.requests.LinkUpdate;
import lombok.AllArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(prefix = "app.bot-client", name = "transport", havingValue = "grpc")
@AllArgsConstructor
public class BotGrpcClient implements BotClient {

    private final BotServiceGrpc.BotServiceBlockingStub botServiceBlockingStub;

    @Override
    public void sendUpdate(LinkUpdate update) {
        botServiceBlockingStub.sendUpdates(backend.academy.linktracker.grpc.bot.LinkUpdate.newBuilder()
                .setEventId(update.eventId().toString())
                .setId(update.id())
                .setUrl(update.url())
                .setDescription(update.description())
                .addAllTgChatIds(update.tgChatIds())
                .build());
    }
}
