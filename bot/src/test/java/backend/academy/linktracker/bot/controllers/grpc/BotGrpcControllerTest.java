package backend.academy.linktracker.bot.controllers.grpc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import backend.academy.linktracker.bot.services.BotUpdatesService;
import backend.academy.linktracker.grpc.bot.LinkUpdate;
import backend.academy.linktracker.grpc.common.Empty;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import io.grpc.stub.StreamObserver;
import java.util.List;
import org.junit.jupiter.api.Test;

class BotGrpcControllerTest {

    private final BotUpdatesService botUpdatesService = mock(BotUpdatesService.class);
    private final StreamObserver<Empty> responseObserver = mockObserver();
    private final BotGrpcController controller = new BotGrpcController(botUpdatesService);

    @Test
    void sendUpdates_whenRequestIsValid_thenDelegatesAndCompletes() {
        LinkUpdate update = validUpdate();

        controller.sendUpdates(update, responseObserver);

        verify(botUpdatesService).sendMessages(1L, "https://example.com", "updated", List.of(10L, 20L));
        verify(responseObserver).onNext(Empty.newBuilder().build());
        verify(responseObserver).onCompleted();
        verify(responseObserver, never()).onError(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void sendUpdates_whenServiceFails_thenReturnsInternalGrpcError() {
        LinkUpdate update = validUpdate();
        IllegalStateException cause = new IllegalStateException("boom");
        doThrow(cause)
                .when(botUpdatesService)
                .sendMessages(eq(1L), eq("https://example.com"), eq("updated"), eq(List.of(10L, 20L)));

        controller.sendUpdates(update, responseObserver);

        var captor = org.mockito.ArgumentCaptor.forClass(Throwable.class);
        verify(responseObserver).onError(captor.capture());
        verify(responseObserver, never()).onNext(org.mockito.ArgumentMatchers.any());
        verify(responseObserver, never()).onCompleted();

        assertThat(captor.getValue()).isInstanceOf(StatusRuntimeException.class);
        StatusRuntimeException exception = (StatusRuntimeException) captor.getValue();
        assertThat(exception.getStatus().getCode()).isEqualTo(Status.Code.INTERNAL);
        assertThat(exception.getStatus().getDescription()).isEqualTo("Failed to send Telegram updates");
        assertThat(exception.getCause()).isSameAs(cause);
    }

    private static LinkUpdate validUpdate() {
        return LinkUpdate.newBuilder()
                .setId(1L)
                .setUrl("https://example.com")
                .setDescription("updated")
                .addAllTgChatIds(List.of(10L, 20L))
                .build();
    }

    @SuppressWarnings("unchecked")
    private static <T> StreamObserver<T> mockObserver() {
        return mock(StreamObserver.class);
    }
}
