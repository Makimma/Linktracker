package backend.academy.linktracker.bot.services;

import backend.academy.linktracker.bot.clients.TelegramClient;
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

    private final TelegramClient telegramClient;

    @Override
    public void sendUpdates(LinkUpdate request, StreamObserver<Empty> responseObserver) {
        try {
            for (Long id : request.getTgChatIdsList()) {
                telegramClient.sendMessage(id, "Обновление: " + request.getUrl() + " " + request.getDescription());
            }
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
