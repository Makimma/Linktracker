package backend.academy.linktracker.scrapper.clients.bot;

import backend.academy.linktracker.grpc.bot.BotServiceGrpc;
import backend.academy.linktracker.scrapper.requests.LinkUpdate;
import io.grpc.StatusRuntimeException;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@AllArgsConstructor
public class BotGrpcClient implements BotClient {

    private final BotServiceGrpc.BotServiceBlockingStub botServiceBlockingStub;

    @Override
    public boolean sendUpdate(LinkUpdate update) {
        if (!isValid(update)) {
            log.atWarn().addKeyValue("linkUpdate", update).log("Skip bot gRPC notification: invalid update payload");
            return false;
        }

        try {
            botServiceBlockingStub.sendUpdates(backend.academy.linktracker.grpc.bot.LinkUpdate.newBuilder()
                    .setId(update.id())
                    .setUrl(update.url())
                    .setDescription(update.description())
                    .addAllTgChatIds(update.tgChatIds())
                    .build());
            return true;
        } catch (StatusRuntimeException ex) {
            logStatusException(update, ex);
            return false;
        } catch (Exception ex) {
            logUnexpectedException(update, ex);
            return false;
        }
    }

    private void logStatusException(LinkUpdate update, StatusRuntimeException ex) {
        log.atWarn()
                .addKeyValue("linkId", update.id())
                .addKeyValue("url", update.url())
                .addKeyValue("chatCount", update.tgChatIds().size())
                .addKeyValue("grpcStatus", ex.getStatus().getCode().name())
                .addKeyValue("errorMessage", resolveMessage(ex))
                .setCause(ex)
                .log("Bot gRPC request failed");
    }

    private void logUnexpectedException(LinkUpdate update, Exception ex) {
        log.atError()
                .addKeyValue("linkId", update.id())
                .addKeyValue("url", update.url())
                .addKeyValue("chatCount", update.tgChatIds().size())
                .addKeyValue("errorMessage", ex.getMessage())
                .setCause(ex)
                .log("Unexpected error during bot gRPC notification");
    }

    private String resolveMessage(StatusRuntimeException ex) {
        String description = ex.getStatus().getDescription();
        return description == null || description.isBlank() ? ex.getMessage() : description;
    }

    private boolean isValid(LinkUpdate update) {
        return update != null
                && update.id() != null
                && update.id() > 0
                && update.url() != null
                && !update.url().isBlank()
                && update.description() != null
                && !update.description().isBlank()
                && update.tgChatIds() != null
                && !update.tgChatIds().isEmpty();
    }
}
