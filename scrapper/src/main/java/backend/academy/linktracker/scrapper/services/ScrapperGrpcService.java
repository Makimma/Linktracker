package backend.academy.linktracker.scrapper.services;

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
import backend.academy.linktracker.scrapper.mappers.LinkResponseMapper;
import io.grpc.Status;
import io.grpc.stub.StreamObserver;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@AllArgsConstructor
public class ScrapperGrpcService extends ScrapperServiceGrpc.ScrapperServiceImplBase {

    private final TelegramChatService telegramChatService;
    private final SubscriptionService subscriptionService;
    private final LinkResponseMapper linkResponseMapper;

    @Override
    public void registerChat(TgChatId tgChatId, StreamObserver<Empty> responseObserver) {
        try {
            telegramChatService.save(tgChatId.getId());
            responseObserver.onNext(Empty.newBuilder().build());
            responseObserver.onCompleted();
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
            telegramChatService.delete(tgChatId.getId());
            responseObserver.onNext(Empty.newBuilder().build());
            responseObserver.onCompleted();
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
            var subscriptions = subscriptionService.getSubscriptions(request.getChatId());
            var response = toGrpcListLinksResponse(linkResponseMapper.toListLinksResponse(subscriptions));
            responseObserver.onNext(response);
            responseObserver.onCompleted();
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
            var subscription =
                    subscriptionService.subscribe(request.getChatId(), request.getLink(), request.getTagsList());
            var response = toGrpcLinkResponse(linkResponseMapper.toLinkResponse(subscription));
            responseObserver.onNext(response);
            responseObserver.onCompleted();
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
            var subscription = subscriptionService.unsubscribe(request.getChatId(), request.getLink());
            var response = toGrpcLinkResponse(linkResponseMapper.toLinkResponse(subscription));
            responseObserver.onNext(response);
            responseObserver.onCompleted();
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
                .addAllLinks(
                        response.links().stream().map(this::toGrpcLinkResponse).toList())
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
