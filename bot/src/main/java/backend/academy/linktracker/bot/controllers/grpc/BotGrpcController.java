package backend.academy.linktracker.bot.controllers.grpc;

import backend.academy.linktracker.grpc.bot.BotServiceGrpc;
import backend.academy.linktracker.grpc.bot.LinkUpdate;
import backend.academy.linktracker.grpc.common.Empty;
import backend.academy.linktracker.bot.services.BotUpdatesService;
import io.grpc.Status;
import io.grpc.stub.StreamObserver;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@AllArgsConstructor
public class BotGrpcController extends BotServiceGrpc.BotServiceImplBase {

    private final BotUpdatesService botUpdatesService;

    @Override
    public void sendUpdates(LinkUpdate update, StreamObserver<Empty> responseObserver) {
        try {
            log.atInfo()
                    .addKeyValue("updateId", update.getId())
                    .addKeyValue("url", update.getUrl())
                    .addKeyValue("tgChatIdsCount", update.getTgChatIdsCount())
                    .log("Received gRPC bot update request");

            botUpdatesService.sendMessages(
                    update.getId(),
                    update.getUrl(),
                    update.getDescription(),
                    update.getTgChatIdsList());

            responseObserver.onNext(Empty.newBuilder().build());
            responseObserver.onCompleted();

            log.atInfo()
                    .addKeyValue("updateId", update.getId())
                    .addKeyValue("tgChatIdsCount", update.getTgChatIdsCount())
                    .log("Completed gRPC bot update request");
        } catch (Exception ex) {
            responseObserver.onError(Status.INTERNAL
                    .withDescription("Failed to send Telegram updates")
                    .withCause(ex)
                    .asRuntimeException());
        }
    }
}
