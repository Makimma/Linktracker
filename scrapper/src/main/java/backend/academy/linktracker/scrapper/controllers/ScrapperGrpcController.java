package backend.academy.linktracker.scrapper.controllers;

import backend.academy.linktracker.grpc.common.Empty;
import backend.academy.linktracker.grpc.scrapper.AddLinkRequest;
import backend.academy.linktracker.grpc.scrapper.GetLinksRequest;
import backend.academy.linktracker.grpc.scrapper.LinkResponse;
import backend.academy.linktracker.grpc.scrapper.ListLinksResponse;
import backend.academy.linktracker.grpc.scrapper.RemoveLinkRequest;
import backend.academy.linktracker.grpc.scrapper.ScrapperServiceGrpc;
import backend.academy.linktracker.grpc.scrapper.TgChatId;
import backend.academy.linktracker.scrapper.exceptions.AlreadyExistsException;
import backend.academy.linktracker.scrapper.exceptions.NotFoundException;
import backend.academy.linktracker.scrapper.services.LinkManagementService;
import backend.academy.linktracker.scrapper.services.TelegramChatManagementService;
import io.grpc.Status;
import io.grpc.stub.StreamObserver;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@AllArgsConstructor
public class ScrapperGrpcController extends ScrapperServiceGrpc.ScrapperServiceImplBase {

    private final TelegramChatManagementService telegramChatManagementService;
    private final LinkManagementService linkManagementService;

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
        } catch (AlreadyExistsException ex) {
            responseObserver.onError(Status.ALREADY_EXISTS
                    .withDescription(ex.getMessage())
                    .withCause(ex)
                    .asRuntimeException());
        } catch (Exception ex) {
            responseObserver.onError(Status.INTERNAL
                    .withDescription("Failed to register chat")
                    .withCause(ex)
                    .asRuntimeException());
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
        } catch (NotFoundException ex) {
            responseObserver.onError(Status.NOT_FOUND
                    .withDescription(ex.getMessage())
                    .withCause(ex)
                    .asRuntimeException());
        } catch (Exception ex) {
            responseObserver.onError(Status.INTERNAL
                    .withDescription("Failed to delete chat")
                    .withCause(ex)
                    .asRuntimeException());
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
        } catch (NotFoundException ex) {
            responseObserver.onError(Status.NOT_FOUND
                    .withDescription(ex.getMessage())
                    .withCause(ex)
                    .asRuntimeException());
        } catch (Exception ex) {
            responseObserver.onError(Status.INTERNAL
                    .withDescription("Failed to get links")
                    .withCause(ex)
                    .asRuntimeException());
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
        } catch (AlreadyExistsException ex) {
            responseObserver.onError(Status.ALREADY_EXISTS
                    .withDescription(ex.getMessage())
                    .withCause(ex)
                    .asRuntimeException());
        } catch (NotFoundException ex) {
            responseObserver.onError(Status.NOT_FOUND
                    .withDescription(ex.getMessage())
                    .withCause(ex)
                    .asRuntimeException());
        } catch (Exception ex) {
            responseObserver.onError(Status.INTERNAL
                    .withDescription("Failed to add link")
                    .withCause(ex)
                    .asRuntimeException());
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
        } catch (NotFoundException ex) {
            responseObserver.onError(Status.NOT_FOUND
                    .withDescription(ex.getMessage())
                    .withCause(ex)
                    .asRuntimeException());
        } catch (Exception ex) {
            responseObserver.onError(Status.INTERNAL
                    .withDescription("Failed to remove link")
                    .withCause(ex)
                    .asRuntimeException());
        }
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
