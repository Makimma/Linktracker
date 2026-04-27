package backend.academy.linktracker.bot.controllers.grpc;

import backend.academy.linktracker.bot.services.BotUpdatesService;
import backend.academy.linktracker.grpc.bot.BotServiceGrpc;
import backend.academy.linktracker.grpc.bot.LinkUpdate;
import backend.academy.linktracker.grpc.common.Empty;
import io.grpc.Status;
import io.grpc.stub.StreamObserver;
import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@AllArgsConstructor
public class BotGrpcService extends BotServiceGrpc.BotServiceImplBase {

    private final BotUpdatesService botUpdatesService;

    @Override
    public void sendUpdates(LinkUpdate update, StreamObserver<Empty> responseObserver) {
        try {
            log.atInfo()
                    .addKeyValue("eventId", update.getEventId())
                    .addKeyValue("updateId", update.getId())
                    .addKeyValue("url", update.getUrl())
                    .addKeyValue("tgChatIdsCount", update.getTgChatIdsCount())
                    .log("Received gRPC bot update request");

            UUID eventId = parseEventId(update.getEventId());
            botUpdatesService.sendMessages(
                    eventId, update.getId(), update.getUrl(), update.getDescription(), update.getTgChatIdsList());

            responseObserver.onNext(Empty.newBuilder().build());
            responseObserver.onCompleted();

            log.atInfo()
                    .addKeyValue("eventId", update.getEventId())
                    .addKeyValue("updateId", update.getId())
                    .addKeyValue("tgChatIdsCount", update.getTgChatIdsCount())
                    .log("Completed gRPC bot update request");
        } catch (IllegalArgumentException ex) {
            responseObserver.onError(Status.INVALID_ARGUMENT
                    .withDescription("Invalid event id")
                    .withCause(ex)
                    .asRuntimeException());
        } catch (Exception ex) {
            responseObserver.onError(Status.INTERNAL
                    .withDescription("Failed to send Telegram updates")
                    .withCause(ex)
                    .asRuntimeException());
        }
    }

    private static UUID parseEventId(String eventId) {
        if (eventId == null || eventId.isBlank()) {
            throw new IllegalArgumentException("event id is required");
        }

        return UUID.fromString(eventId);
    }
}
