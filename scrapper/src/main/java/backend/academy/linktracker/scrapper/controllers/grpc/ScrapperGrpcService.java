package backend.academy.linktracker.scrapper.controllers.grpc;

import backend.academy.linktracker.grpc.common.Empty;
import backend.academy.linktracker.grpc.scrapper.AddLinkRequest;
import backend.academy.linktracker.grpc.scrapper.ChatExistsResponse;
import backend.academy.linktracker.grpc.scrapper.GetLinksRequest;
import backend.academy.linktracker.grpc.scrapper.LinkResponse;
import backend.academy.linktracker.grpc.scrapper.ListLinksResponse;
import backend.academy.linktracker.grpc.scrapper.RemoveLinkRequest;
import backend.academy.linktracker.grpc.scrapper.SaveTrackSessionLinkRequest;
import backend.academy.linktracker.grpc.scrapper.ScrapperServiceGrpc;
import backend.academy.linktracker.grpc.scrapper.TgChatId;
import backend.academy.linktracker.grpc.scrapper.TrackSessionExistsResponse;
import backend.academy.linktracker.scrapper.exceptions.AlreadyExistsException;
import backend.academy.linktracker.scrapper.exceptions.NotFoundException;
import backend.academy.linktracker.scrapper.services.LinkManagementService;
import backend.academy.linktracker.scrapper.services.TelegramChatManagementService;
import backend.academy.linktracker.scrapper.services.TrackSessionService;
import io.grpc.Status;
import io.grpc.stub.StreamObserver;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@AllArgsConstructor
public class ScrapperGrpcService extends ScrapperServiceGrpc.ScrapperServiceImplBase {

    private final TelegramChatManagementService telegramChatManagementService;
    private final LinkManagementService linkManagementService;
    private final TrackSessionService trackSessionService;

    @Override
    public void registerChat(TgChatId tgChatId, StreamObserver<Empty> responseObserver) {
        try {
            log.atInfo()
                    .addKeyValue("chatId", tgChatId.getId())
                    .log("Received gRPC register chat request");

            telegramChatManagementService.createChat(tgChatId.getId());

            responseObserver.onNext(Empty.newBuilder().build());
            responseObserver.onCompleted();

            log.atInfo()
                    .addKeyValue("chatId", tgChatId.getId())
                    .log("Completed gRPC register chat request");
        } catch (Exception ex) {
            handleError(ex, "Failed to register chat", responseObserver);
        }
    }

    @Override
    public void deleteChat(TgChatId tgChatId, StreamObserver<Empty> responseObserver) {
        try {
            log.atInfo()
                    .addKeyValue("chatId", tgChatId.getId())
                    .log("Received gRPC delete chat request");

            telegramChatManagementService.deleteChat(tgChatId.getId());

            responseObserver.onNext(Empty.newBuilder().build());
            responseObserver.onCompleted();

            log.atInfo()
                    .addKeyValue("chatId", tgChatId.getId())
                    .log("Completed gRPC delete chat request");
        } catch (Exception ex) {
            handleError(ex, "Failed to delete chat", responseObserver);
        }
    }

    @Override
    public void chatExists(TgChatId tgChatId, StreamObserver<ChatExistsResponse> responseObserver) {
        try {
            log.atInfo()
                    .addKeyValue("chatId", tgChatId.getId())
                    .log("Received gRPC chat exists request");

            var response = ChatExistsResponse.newBuilder()
                    .setExists(telegramChatManagementService.chatExists(tgChatId.getId()))
                    .build();

            responseObserver.onNext(response);
            responseObserver.onCompleted();

            log.atInfo()
                    .addKeyValue("chatId", tgChatId.getId())
                    .addKeyValue("exists", response.getExists())
                    .log("Completed gRPC chat exists request");
        } catch (Exception ex) {
            handleError(ex, "Failed to check chat existence", responseObserver);
        }
    }

    @Override
    public void startTrackSession(
            TgChatId tgChatId, StreamObserver<backend.academy.linktracker.grpc.scrapper.TrackSessionResponse> responseObserver) {
        try {
            log.atInfo()
                    .addKeyValue("chatId", tgChatId.getId())
                    .log("Received gRPC start track session request");

            var response = toGrpcTrackSessionResponse(trackSessionService.start(tgChatId.getId()));

            responseObserver.onNext(response);
            responseObserver.onCompleted();

            log.atInfo()
                    .addKeyValue("chatId", tgChatId.getId())
                    .addKeyValue("step", response.getStep())
                    .log("Completed gRPC start track session request");
        } catch (Exception ex) {
            handleError(ex, "Failed to start track session", responseObserver);
        }
    }

    @Override
    public void getTrackSession(
            TgChatId tgChatId, StreamObserver<backend.academy.linktracker.grpc.scrapper.TrackSessionResponse> responseObserver) {
        try {
            log.atInfo()
                    .addKeyValue("chatId", tgChatId.getId())
                    .log("Received gRPC get track session request");

            var response = toGrpcTrackSessionResponse(trackSessionService.getSession(tgChatId.getId()));

            responseObserver.onNext(response);
            responseObserver.onCompleted();

            log.atInfo()
                    .addKeyValue("chatId", tgChatId.getId())
                    .addKeyValue("step", response.getStep())
                    .log("Completed gRPC get track session request");
        } catch (Exception ex) {
            handleError(ex, "Failed to get track session", responseObserver);
        }
    }

    @Override
    public void trackSessionExists(
            TgChatId tgChatId, StreamObserver<TrackSessionExistsResponse> responseObserver) {
        try {
            log.atInfo()
                    .addKeyValue("chatId", tgChatId.getId())
                    .log("Received gRPC track session exists request");

            var response = TrackSessionExistsResponse.newBuilder()
                    .setExists(trackSessionService.exists(tgChatId.getId()))
                    .build();

            responseObserver.onNext(response);
            responseObserver.onCompleted();

            log.atInfo()
                    .addKeyValue("chatId", tgChatId.getId())
                    .addKeyValue("exists", response.getExists())
                    .log("Completed gRPC track session exists request");
        } catch (Exception ex) {
            handleError(ex, "Failed to check track session existence", responseObserver);
        }
    }

    @Override
    public void saveTrackSessionLink(
            SaveTrackSessionLinkRequest request,
            StreamObserver<backend.academy.linktracker.grpc.scrapper.TrackSessionResponse> responseObserver) {
        try {
            log.atInfo()
                    .addKeyValue("chatId", request.getChatId())
                    .addKeyValue("link", request.getLink())
                    .log("Received gRPC save track session link request");

            var response = toGrpcTrackSessionResponse(trackSessionService.saveLink(request.getChatId(), request.getLink()));

            responseObserver.onNext(response);
            responseObserver.onCompleted();

            log.atInfo()
                    .addKeyValue("chatId", request.getChatId())
                    .addKeyValue("step", response.getStep())
                    .addKeyValue("link", response.getLink())
                    .log("Completed gRPC save track session link request");
        } catch (Exception ex) {
            handleError(ex, "Failed to save track session link", responseObserver);
        }
    }

    @Override
    public void deleteTrackSession(TgChatId tgChatId, StreamObserver<Empty> responseObserver) {
        try {
            log.atInfo()
                    .addKeyValue("chatId", tgChatId.getId())
                    .log("Received gRPC delete track session request");

            trackSessionService.deleteSession(tgChatId.getId());

            responseObserver.onNext(Empty.newBuilder().build());
            responseObserver.onCompleted();

            log.atInfo()
                    .addKeyValue("chatId", tgChatId.getId())
                    .log("Completed gRPC delete track session request");
        } catch (Exception ex) {
            handleError(ex, "Failed to delete track session", responseObserver);
        }
    }

    @Override
    public void getLinks(GetLinksRequest request, StreamObserver<ListLinksResponse> responseObserver) {
        try {
            log.atInfo()
                    .addKeyValue("chatId", request.getChatId())
                    .log("Received gRPC get links request");

            var response = toGrpcListLinksResponse(linkManagementService.getLinks(request.getChatId()));

            responseObserver.onNext(response);
            responseObserver.onCompleted();

            log.atInfo()
                    .addKeyValue("chatId", request.getChatId())
                    .addKeyValue("linksCount", response.getLinksCount())
                    .log("Completed gRPC get links request");
        } catch (Exception ex) {
            handleError(ex, "Failed to get links", responseObserver);
        }
    }

    @Override
    public void addLink(AddLinkRequest request, StreamObserver<LinkResponse> responseObserver) {
        try {
            log.atInfo()
                    .addKeyValue("chatId", request.getChatId())
                    .addKeyValue("link", request.getLink())
                    .addKeyValue("tagsCount", request.getTagsCount())
                    .log("Received gRPC add link request");

            var response = toGrpcLinkResponse(linkManagementService.addLink(
                    request.getChatId(),
                    new backend.academy.linktracker.scrapper.requests.AddLinkRequest(
                            request.getLink(), request.getTagsList())));

            responseObserver.onNext(response);
            responseObserver.onCompleted();

            log.atInfo()
                    .addKeyValue("chatId", request.getChatId())
                    .addKeyValue("link", request.getLink())
                    .log("Completed gRPC add link request");
        } catch (Exception ex) {
            handleError(ex, "Failed to add link", responseObserver);
        }
    }

    @Override
    public void removeLink(RemoveLinkRequest request, StreamObserver<LinkResponse> responseObserver) {
        try {
            log.atInfo()
                    .addKeyValue("chatId", request.getChatId())
                    .addKeyValue("link", request.getLink())
                    .log("Received gRPC remove link request");

            var response = toGrpcLinkResponse(linkManagementService.deleteLink(
                    request.getChatId(),
                    new backend.academy.linktracker.scrapper.requests.RemoveLinkRequest(request.getLink())));

            responseObserver.onNext(response);
            responseObserver.onCompleted();

            log.atInfo()
                    .addKeyValue("chatId", request.getChatId())
                    .addKeyValue("link", request.getLink())
                    .log("Completed gRPC remove link request");
        } catch (Exception ex) {
            handleError(ex, "Failed to remove link", responseObserver);
        }
    }

    private void handleError(Exception ex, String fallbackMessage, StreamObserver<?> responseObserver) {
        log.atError()
                .setCause(ex)
                .addKeyValue("exceptionType", ex.getClass().getSimpleName())
                .addKeyValue("fallbackMessage", fallbackMessage)
                .log("gRPC request processing failed");

        Status status = switch (ex) {
            case AlreadyExistsException alreadyExistsException -> Status.ALREADY_EXISTS.withDescription(
                    alreadyExistsException.getMessage());
            case NotFoundException notFoundException -> Status.NOT_FOUND.withDescription(notFoundException.getMessage());
            default -> Status.INTERNAL.withDescription(fallbackMessage);
        };

        responseObserver.onError(status.withCause(ex).asRuntimeException());
    }

    private backend.academy.linktracker.grpc.scrapper.TrackSessionResponse toGrpcTrackSessionResponse(
            backend.academy.linktracker.scrapper.entities.TrackSession session) {
        return backend.academy.linktracker.grpc.scrapper.TrackSessionResponse.newBuilder()
                .setChatId(session.getChatId())
                .setStep(session.getStep().name())
                .setLink(session.getLink() == null ? "" : session.getLink())
                .build();
    }

    private ListLinksResponse toGrpcListLinksResponse(
            backend.academy.linktracker.scrapper.responses.ListLinksResponse response) {
        return ListLinksResponse.newBuilder()
                .addAllLinks(response.links().stream().map(this::toGrpcLinkResponse).toList())
                .setSize(response.size())
                .build();
    }

    private LinkResponse toGrpcLinkResponse(backend.academy.linktracker.scrapper.responses.LinkResponse response) {
        return LinkResponse.newBuilder()
                .setId(response.id())
                .setUrl(response.url())
                .addAllTags(response.tags())
                .build();
    }
}
