package backend.academy.linktracker.scrapper.clients.bot;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import backend.academy.linktracker.grpc.bot.BotServiceGrpc;
import backend.academy.linktracker.grpc.common.Empty;
import backend.academy.linktracker.scrapper.requests.LinkUpdate;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;

class BotGrpcClientTest {

    private final BotServiceGrpc.BotServiceBlockingStub botServiceBlockingStub =
            Mockito.mock(BotServiceGrpc.BotServiceBlockingStub.class);
    private final BotGrpcClient client = new BotGrpcClient(botServiceBlockingStub);

    @Test
    void sendUpdate_whenPayloadIsValid_thenSendsGrpcRequest() {
        LinkUpdate update = validUpdate();
        when(botServiceBlockingStub.sendUpdates(any()))
                .thenReturn(Empty.newBuilder().build());

        client.sendUpdate(update);

        ArgumentCaptor<backend.academy.linktracker.grpc.bot.LinkUpdate> captor =
                ArgumentCaptor.forClass(backend.academy.linktracker.grpc.bot.LinkUpdate.class);
        verify(botServiceBlockingStub).sendUpdates(captor.capture());
        assertThat(captor.getValue().getEventId()).isEqualTo(update.eventId().toString());
        assertThat(captor.getValue().getId()).isEqualTo(1L);
        assertThat(captor.getValue().getUrl()).isEqualTo("https://github.com/user/repo");
        assertThat(captor.getValue().getDescription()).isEqualTo("updated");
        assertThat(captor.getValue().getTgChatIdsList()).containsExactly(1L, 2L);
    }

    @Test
    void sendUpdate_whenGrpcStatusErrorOccurs_thenThrowsException() {
        LinkUpdate update = validUpdate();
        when(botServiceBlockingStub.sendUpdates(any()))
                .thenThrow(Status.INTERNAL.withDescription("boom").asRuntimeException());

        assertThatThrownBy(() -> client.sendUpdate(update)).isInstanceOf(StatusRuntimeException.class);
    }

    @Test
    void sendUpdate_whenUnexpectedErrorOccurs_thenThrowsException() {
        LinkUpdate update = validUpdate();
        when(botServiceBlockingStub.sendUpdates(any())).thenThrow(new IllegalStateException("boom"));

        assertThatThrownBy(() -> client.sendUpdate(update)).isInstanceOf(IllegalStateException.class);
    }

    private static LinkUpdate validUpdate() {
        return new LinkUpdate(
                UUID.fromString("11111111-1111-1111-1111-111111111111"),
                1L,
                "https://github.com/user/repo",
                "updated",
                "octocat",
                java.util.List.of(1L, 2L));
    }
}
