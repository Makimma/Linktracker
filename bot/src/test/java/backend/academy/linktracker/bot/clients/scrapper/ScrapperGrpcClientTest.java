package backend.academy.linktracker.bot.clients.scrapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import backend.academy.linktracker.bot.exceptions.AlreadyExistsException;
import backend.academy.linktracker.bot.exceptions.BadRequestException;
import backend.academy.linktracker.bot.exceptions.NotFoundException;
import backend.academy.linktracker.bot.exceptions.RequestException;
import backend.academy.linktracker.bot.exceptions.UnavailableException;
import backend.academy.linktracker.bot.requests.AddLinkRequest;
import backend.academy.linktracker.bot.requests.RemoveLinkRequest;
import backend.academy.linktracker.bot.responses.LinkResponse;
import backend.academy.linktracker.bot.responses.ListLinksResponse;
import backend.academy.linktracker.bot.state.TrackSession;
import backend.academy.linktracker.bot.state.TrackStep;
import backend.academy.linktracker.grpc.common.Empty;
import backend.academy.linktracker.grpc.scrapper.ScrapperServiceGrpc;
import io.grpc.Status;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;

class ScrapperGrpcClientTest {

    private final ScrapperServiceGrpc.ScrapperServiceBlockingStub scrapperServiceBlockingStub =
            Mockito.mock(ScrapperServiceGrpc.ScrapperServiceBlockingStub.class);
    private final ScrapperGrpcClient client = new ScrapperGrpcClient(scrapperServiceBlockingStub);

    @Test
    void createChat_whenCallSucceeds_thenDelegatesToStub() {
        when(scrapperServiceBlockingStub.registerChat(any()))
                .thenReturn(Empty.newBuilder().build());

        client.createChat(1L);

        ArgumentCaptor<backend.academy.linktracker.grpc.scrapper.TgChatId> captor =
                ArgumentCaptor.forClass(backend.academy.linktracker.grpc.scrapper.TgChatId.class);
        verify(scrapperServiceBlockingStub).registerChat(captor.capture());
        assertThat(captor.getValue().getId()).isEqualTo(1L);
    }

    @Test
    void createChat_whenStatusIsAlreadyExists_thenThrowsAlreadyExistsException() {
        when(scrapperServiceBlockingStub.registerChat(any()))
                .thenThrow(Status.ALREADY_EXISTS
                        .withDescription("Chat already exists")
                        .asRuntimeException());

        assertThatThrownBy(() -> client.createChat(1L))
                .isInstanceOf(AlreadyExistsException.class)
                .hasMessage("Chat already exists");
    }

    @Test
    void createChat_whenStatusIsAlreadyExistsWithoutDescription_thenUsesRestCompatibleFallback() {
        when(scrapperServiceBlockingStub.registerChat(any()))
                .thenThrow(Status.ALREADY_EXISTS.asRuntimeException());

        assertThatThrownBy(() -> client.createChat(1L))
                .isInstanceOf(AlreadyExistsException.class)
                .hasMessage("Chat already exists");
    }

    @Test
    void getLinks_whenCallSucceeds_thenMapsGrpcResponse() {
        when(scrapperServiceBlockingStub.getLinks(any()))
                .thenReturn(backend.academy.linktracker.grpc.scrapper.ListLinksResponse.newBuilder()
                        .addLinks(backend.academy.linktracker.grpc.scrapper.LinkResponse.newBuilder()
                                .setId(1L)
                                .setUrl("https://github.com/user/repo")
                                .addTags("work")
                                .build())
                        .setSize(1)
                        .build());

        ListLinksResponse response = client.getLinks(1L);

        assertThat(response.size()).isEqualTo(1);
        assertThat(response.links())
                .containsExactly(new LinkResponse(1L, "https://github.com/user/repo", java.util.List.of("work")));
    }

    @Test
    void getLinks_whenStatusIsNotFound_thenThrowsNotFoundException() {
        when(scrapperServiceBlockingStub.getLinks(any()))
                .thenThrow(
                        Status.NOT_FOUND.withDescription("Chat doesn't exist").asRuntimeException());

        assertThatThrownBy(() -> client.getLinks(1L))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("Chat doesn't exist");
    }

    @Test
    void chatExists_whenGrpcExistsReturnsTrue_thenReturnsTrue() {
        when(scrapperServiceBlockingStub.chatExists(any()))
                .thenReturn(backend.academy.linktracker.grpc.scrapper.ChatExistsResponse.newBuilder()
                        .setExists(true)
                        .build());

        boolean result = client.chatExists(1L);

        assertThat(result).isTrue();
    }

    @Test
    void chatExists_whenGrpcExistsReturnsFalse_thenReturnsFalse() {
        when(scrapperServiceBlockingStub.chatExists(any()))
                .thenReturn(backend.academy.linktracker.grpc.scrapper.ChatExistsResponse.newBuilder()
                        .setExists(false)
                        .build());

        boolean result = client.chatExists(1L);

        assertThat(result).isFalse();
    }

    @Test
    void startTrackSession_whenGrpcCallSucceeds_thenReturnsMappedSession() {
        when(scrapperServiceBlockingStub.startTrackSession(any()))
                .thenReturn(backend.academy.linktracker.grpc.scrapper.TrackSessionResponse.newBuilder()
                        .setChatId(1L)
                        .setStep(TrackStep.WAITING_LINK.name())
                        .build());

        TrackSession result = client.startTrackSession(1L);

        assertThat(result.getChatId()).isEqualTo(1L);
        assertThat(result.getStep()).isEqualTo(TrackStep.WAITING_LINK);
        assertThat(result.getLink()).isNull();
    }

    @Test
    void getTrackSession_whenStatusIsNotFound_thenThrowsNotFoundException() {
        when(scrapperServiceBlockingStub.getTrackSession(any()))
                .thenThrow(Status.NOT_FOUND
                        .withDescription("Track session doesn't exist")
                        .asRuntimeException());

        assertThatThrownBy(() -> client.getTrackSession(1L))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("Track session doesn't exist");
    }

    @Test
    void trackSessionExists_whenGrpcExistsReturnsFalse_thenReturnsFalse() {
        when(scrapperServiceBlockingStub.trackSessionExists(any()))
                .thenReturn(backend.academy.linktracker.grpc.scrapper.TrackSessionExistsResponse.newBuilder()
                        .setExists(false)
                        .build());

        boolean result = client.trackSessionExists(1L);

        assertThat(result).isFalse();
    }

    @Test
    void createLink_whenStatusIsAlreadyExists_thenThrowsAlreadyExistsException() {
        AddLinkRequest request = new AddLinkRequest("https://github.com/user/repo", java.util.List.of("work"));
        when(scrapperServiceBlockingStub.addLink(any()))
                .thenThrow(Status.ALREADY_EXISTS
                        .withDescription("Link already tracked")
                        .asRuntimeException());

        assertThatThrownBy(() -> client.createLink(1L, request))
                .isInstanceOf(AlreadyExistsException.class)
                .hasMessage("Link already tracked");
    }

    @Test
    void deleteLink_whenStatusIsNotFound_thenThrowsNotFoundException() {
        RemoveLinkRequest request = new RemoveLinkRequest("https://github.com/user/repo");
        when(scrapperServiceBlockingStub.removeLink(any()))
                .thenThrow(Status.NOT_FOUND
                        .withDescription("Chat or link doesn't exist")
                        .asRuntimeException());

        assertThatThrownBy(() -> client.deleteLink(1L, request))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("Chat or link doesn't exist");
    }

    @Test
    void deleteLink_whenStatusIsNotFoundWithoutDescription_thenUsesRestCompatibleFallback() {
        RemoveLinkRequest request = new RemoveLinkRequest("https://github.com/user/repo");
        when(scrapperServiceBlockingStub.removeLink(any()))
                .thenThrow(Status.NOT_FOUND.asRuntimeException());

        assertThatThrownBy(() -> client.deleteLink(1L, request))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("Chat or link doesn't exist");
    }

    @Test
    void deleteChat_whenStatusIsInvalidArgument_thenThrowsBadRequestException() {
        when(scrapperServiceBlockingStub.deleteChat(any()))
                .thenThrow(Status.INVALID_ARGUMENT
                        .withDescription("Invalid chat id")
                        .asRuntimeException());

        assertThatThrownBy(() -> client.deleteChat(1L))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("Invalid chat id");
    }

    @Test
    void deleteChat_whenStatusIsInvalidArgumentWithoutDescription_thenUsesRestCompatibleFallback() {
        when(scrapperServiceBlockingStub.deleteChat(any()))
                .thenThrow(Status.INVALID_ARGUMENT.asRuntimeException());

        assertThatThrownBy(() -> client.deleteChat(1L))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("Invalid chat id");
    }

    @Test
    void createChat_whenStatusIsUnavailable_thenThrowsUnavailableException() {
        when(scrapperServiceBlockingStub.registerChat(any())).thenThrow(Status.UNAVAILABLE.asRuntimeException());

        assertThatThrownBy(() -> client.createChat(1L))
                .isInstanceOf(UnavailableException.class)
                .hasMessage("Scrapper is unavailable");
    }

    @Test
    void createChat_whenStatusIsInternal_thenThrowsRequestException() {
        when(scrapperServiceBlockingStub.registerChat(any()))
                .thenThrow(Status.INTERNAL.asRuntimeException());

        assertThatThrownBy(() -> client.createChat(1L))
                .isInstanceOf(RequestException.class)
                .hasMessage("Failed to create chat in scrapper");
    }
}
