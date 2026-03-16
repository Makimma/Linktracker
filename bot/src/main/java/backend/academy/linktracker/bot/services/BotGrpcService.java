package backend.academy.linktracker.bot.services;

import backend.academy.linktracker.grpc.bot.BotServiceGrpc;
import backend.academy.linktracker.grpc.bot.LinkUpdate;
import backend.academy.linktracker.grpc.common.Empty;
import io.grpc.Status;
import io.grpc.stub.StreamObserver;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@AllArgsConstructor
public class BotGrpcService extends BotServiceGrpc.BotServiceImplBase {

    private final BotUpdatesService botUpdatesService;

    @Override
    public void sendUpdates(LinkUpdate update, StreamObserver<Empty> responseObserver) {
        try {
            botUpdatesService.sendMessages(
                update.getId(),
                update.getUrl(),
                update.getDescription(),
                update.getTgChatIdsList());

            responseObserver.onNext(Empty.newBuilder().build());
            responseObserver.onCompleted();
        } catch (Exception ex) {
            responseObserver.onError(Status.INTERNAL
                    .withDescription("Failed to send Telegram updates")
                    .withCause(ex)
                    .asRuntimeException());
        }
    }
}
