package backend.academy.linktracker.scrapper.controllers.grpc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import backend.academy.linktracker.grpc.common.Empty;
import backend.academy.linktracker.grpc.scrapper.AddLinkRequest;
import backend.academy.linktracker.grpc.scrapper.LinkResponse;
import backend.academy.linktracker.grpc.scrapper.TgChatId;
import backend.academy.linktracker.scrapper.entities.TrackSession;
import backend.academy.linktracker.scrapper.entities.TrackStep;
import backend.academy.linktracker.scrapper.exceptions.AlreadyExistsException;
import backend.academy.linktracker.scrapper.exceptions.ConflictException;
import backend.academy.linktracker.scrapper.responses.common.ListLinksResponse;
import backend.academy.linktracker.scrapper.services.LinkManagementService;
import backend.academy.linktracker.scrapper.services.TelegramChatManagementService;
import backend.academy.linktracker.scrapper.services.TrackSessionService;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import io.grpc.stub.StreamObserver;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class ScrapperGrpcServiceTest {

    private final TelegramChatManagementService telegramChatManagementService =
            mock(TelegramChatManagementService.class);
    private final LinkManagementService linkManagementService = mock(LinkManagementService.class);
    private final TrackSessionService trackSessionService = mock(TrackSessionService.class);
    private final ScrapperGrpcService controller =
            new ScrapperGrpcService(telegramChatManagementService, linkManagementService, trackSessionService);

    @Test
    void registerChat_whenRequestIsValid_thenDelegatesAndCompletes() {
        StreamObserver<Empty> responseObserver = mockObserver();

        controller.registerChat(TgChatId.newBuilder().setId(1L).build(), responseObserver);

        verify(telegramChatManagementService).createChat(1L);
        verify(responseObserver).onNext(Empty.newBuilder().build());
        verify(responseObserver).onCompleted();
        verify(responseObserver, never()).onError(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void startTrackSession_whenRequestIsValid_thenDelegatesAndCompletes() {
        var responseObserver = mockObserverForTrackSession();
        when(trackSessionService.start(1L)).thenReturn(new TrackSession(1L, TrackStep.WAITING_LINK, null));

        controller.startTrackSession(TgChatId.newBuilder().setId(1L).build(), responseObserver);

        var captor = ArgumentCaptor.forClass(backend.academy.linktracker.grpc.scrapper.TrackSessionResponse.class);
        verify(responseObserver).onNext(captor.capture());
        verify(responseObserver).onCompleted();
        verify(responseObserver, never()).onError(org.mockito.ArgumentMatchers.any());
        assertThat(captor.getValue().getChatId()).isEqualTo(1L);
        assertThat(captor.getValue().getStep()).isEqualTo("WAITING_LINK");
        assertThat(captor.getValue().getLink()).isEmpty();
    }

    @Test
    void addLink_whenServiceFailsWithAlreadyExists_thenReturnsAlreadyExistsGrpcError() {
        StreamObserver<LinkResponse> responseObserver = mockObserver();
        AddLinkRequest request = AddLinkRequest.newBuilder()
                .setChatId(1L)
                .setLink("https://github.com/user/repo")
                .addAllTags(List.of("work"))
                .build();
        AlreadyExistsException cause = new AlreadyExistsException("Link already tracked");
        doThrow(cause)
                .when(linkManagementService)
                .addLink(
                        eq(1L),
                        eq(new backend.academy.linktracker.scrapper.requests.AddLinkRequest(
                                "https://github.com/user/repo", List.of("work"))));

        controller.addLink(request, responseObserver);

        ArgumentCaptor<Throwable> captor = ArgumentCaptor.forClass(Throwable.class);
        verify(responseObserver).onError(captor.capture());
        verify(responseObserver, never()).onNext(org.mockito.ArgumentMatchers.any());
        verify(responseObserver, never()).onCompleted();

        assertThat(captor.getValue()).isInstanceOf(StatusRuntimeException.class);
        StatusRuntimeException exception = (StatusRuntimeException) captor.getValue();
        assertThat(exception.getStatus().getCode()).isEqualTo(Status.Code.ALREADY_EXISTS);
        assertThat(exception.getStatus().getDescription()).isEqualTo("Link already tracked");
        assertThat(exception.getCause()).isSameAs(cause);
    }

    @Test
    void addLink_whenServiceFailsWithConflict_thenReturnsAlreadyExistsGrpcError() {
        StreamObserver<LinkResponse> responseObserver = mockObserver();
        AddLinkRequest request = AddLinkRequest.newBuilder()
                .setChatId(1L)
                .setLink("https://github.com/user/repo")
                .addAllTags(List.of("work"))
                .build();
        ConflictException cause = new ConflictException(
                "Subscription already exists: chatId=1, linkId=10, url=https://github.com/user/repo");
        doThrow(cause)
                .when(linkManagementService)
                .addLink(
                        eq(1L),
                        eq(new backend.academy.linktracker.scrapper.requests.AddLinkRequest(
                                "https://github.com/user/repo", List.of("work"))));

        controller.addLink(request, responseObserver);

        ArgumentCaptor<Throwable> captor = ArgumentCaptor.forClass(Throwable.class);
        verify(responseObserver).onError(captor.capture());
        verify(responseObserver, never()).onNext(org.mockito.ArgumentMatchers.any());
        verify(responseObserver, never()).onCompleted();

        assertThat(captor.getValue()).isInstanceOf(StatusRuntimeException.class);
        StatusRuntimeException exception = (StatusRuntimeException) captor.getValue();
        assertThat(exception.getStatus().getCode()).isEqualTo(Status.Code.ALREADY_EXISTS);
        assertThat(exception.getStatus().getDescription())
                .isEqualTo("Subscription already exists: chatId=1, linkId=10, url=https://github.com/user/repo");
        assertThat(exception.getCause()).isSameAs(cause);
    }

    @Test
    void getLinks_whenRequestIsValid_thenMapsResponseAndCompletes() {
        StreamObserver<backend.academy.linktracker.grpc.scrapper.ListLinksResponse> responseObserver = mockObserver();
        when(linkManagementService.getLinks(1L))
                .thenReturn(new ListLinksResponse(
                        List.of(new backend.academy.linktracker.scrapper.responses.common.LinkResponse(
                                2L, "https://github.com/user/repo", List.of("work"))),
                        1));

        controller.getLinks(
                backend.academy.linktracker.grpc.scrapper.GetLinksRequest.newBuilder()
                        .setChatId(1L)
                        .build(),
                responseObserver);

        var captor = ArgumentCaptor.forClass(backend.academy.linktracker.grpc.scrapper.ListLinksResponse.class);
        verify(responseObserver).onNext(captor.capture());
        verify(responseObserver).onCompleted();
        verify(responseObserver, never()).onError(org.mockito.ArgumentMatchers.any());
        assertThat(captor.getValue().getSize()).isEqualTo(1);
        assertThat(captor.getValue().getLinksCount()).isEqualTo(1);
        assertThat(captor.getValue().getLinks(0).getId()).isEqualTo(2L);
        assertThat(captor.getValue().getLinks(0).getUrl()).isEqualTo("https://github.com/user/repo");
        assertThat(captor.getValue().getLinks(0).getTagsList()).containsExactly("work");
    }

    @SuppressWarnings("unchecked")
    private static <T> StreamObserver<T> mockObserver() {
        return mock(StreamObserver.class);
    }

    @SuppressWarnings("unchecked")
    private static StreamObserver<backend.academy.linktracker.grpc.scrapper.TrackSessionResponse>
            mockObserverForTrackSession() {
        return mock(StreamObserver.class);
    }
}
