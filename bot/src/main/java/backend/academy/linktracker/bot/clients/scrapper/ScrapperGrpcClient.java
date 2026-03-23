package backend.academy.linktracker.bot.clients.scrapper;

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
import backend.academy.linktracker.grpc.scrapper.ScrapperServiceGrpc;
import io.grpc.StatusRuntimeException;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@ConditionalOnProperty(
        prefix = "app.scrapper-client",
        name = "transport",
        havingValue = "grpc")
@AllArgsConstructor
public class ScrapperGrpcClient implements ScrapperClient {

    private final ScrapperServiceGrpc.ScrapperServiceBlockingStub scrapperServiceBlockingStub;

    @Override
    public void createChat(Long id) {
        try {
            scrapperServiceBlockingStub.registerChat(backend.academy.linktracker.grpc.scrapper.TgChatId.newBuilder()
                    .setId(id)
                    .build());
        } catch (StatusRuntimeException ex) {
            logStatusException("createChat", id, null, ex);
            throw mapException(ex, "Failed to create chat in scrapper", "Invalid chat id", null, "Chat already exists");
        }
    }

    @Override
    public void deleteChat(Long id) {
        try {
            scrapperServiceBlockingStub.deleteChat(backend.academy.linktracker.grpc.scrapper.TgChatId.newBuilder()
                    .setId(id)
                    .build());
        } catch (StatusRuntimeException ex) {
            logStatusException("deleteChat", id, null, ex);
            throw mapException(ex, "Failed to delete chat in scrapper", "Invalid chat id", "Chat doesn't exist", null);
        }
    }

    @Override
    public ListLinksResponse getLinks(Long chatId) {
        try {
            var response = scrapperServiceBlockingStub.getLinks(
                    backend.academy.linktracker.grpc.scrapper.GetLinksRequest.newBuilder()
                            .setChatId(chatId)
                            .build());
            return new ListLinksResponse(
                    response.getLinksList().stream()
                            .map(link -> new LinkResponse(link.getId(), link.getUrl(), link.getTagsList()))
                            .toList(),
                    response.getSize());
        } catch (StatusRuntimeException ex) {
            logStatusException("getLinks", chatId, null, ex);
            throw mapException(ex, "Failed to get links from scrapper", "Invalid chat id", "Chat doesn't exist", null);
        }
    }

    @Override
    public boolean chatExists(Long chatId) {
        try {
            return scrapperServiceBlockingStub
                    .chatExists(backend.academy.linktracker.grpc.scrapper.TgChatId.newBuilder()
                            .setId(chatId)
                            .build())
                    .getExists();
        } catch (StatusRuntimeException ex) {
            logStatusException("chatExists", chatId, null, ex);
            switch (ex.getStatus().getCode()) {
                case INVALID_ARGUMENT -> throw new BadRequestException("Invalid chat id", ex);
                case UNAVAILABLE -> throw new UnavailableException("Scrapper is unavailable", ex);
                default -> throw new RequestException("Failed to check chat in scrapper", ex);
            }
        }
    }

    @Override
    public TrackSession startTrackSession(Long chatId) {
        try {
            return toTrackSession(scrapperServiceBlockingStub.startTrackSession(
                    backend.academy.linktracker.grpc.scrapper.TgChatId.newBuilder()
                            .setId(chatId)
                            .build()));
        } catch (StatusRuntimeException ex) {
            logStatusException("startTrackSession", chatId, null, ex);
            throw mapException(ex, "Failed to start track session in scrapper", "Invalid chat id", null, null);
        }
    }

    @Override
    public TrackSession getTrackSession(Long chatId) {
        try {
            return toTrackSession(scrapperServiceBlockingStub.getTrackSession(
                    backend.academy.linktracker.grpc.scrapper.TgChatId.newBuilder()
                            .setId(chatId)
                            .build()));
        } catch (StatusRuntimeException ex) {
            logStatusException("getTrackSession", chatId, null, ex);
            throw mapException(
                    ex,
                    "Failed to get track session from scrapper",
                    "Invalid chat id",
                    "Track session doesn't exist",
                    null);
        }
    }

    @Override
    public boolean trackSessionExists(Long chatId) {
        try {
            return scrapperServiceBlockingStub
                    .trackSessionExists(backend.academy.linktracker.grpc.scrapper.TgChatId.newBuilder()
                            .setId(chatId)
                            .build())
                    .getExists();
        } catch (StatusRuntimeException ex) {
            logStatusException("trackSessionExists", chatId, null, ex);
            switch (ex.getStatus().getCode()) {
                case INVALID_ARGUMENT -> throw new BadRequestException("Invalid chat id", ex);
                case UNAVAILABLE -> throw new UnavailableException("Scrapper is unavailable", ex);
                default -> throw new RequestException("Failed to check track session in scrapper", ex);
            }
        }
    }

    @Override
    public TrackSession saveTrackSessionLink(Long chatId, String link) {
        try {
            return toTrackSession(scrapperServiceBlockingStub.saveTrackSessionLink(
                    backend.academy.linktracker.grpc.scrapper.SaveTrackSessionLinkRequest.newBuilder()
                            .setChatId(chatId)
                            .setLink(link)
                            .build()));
        } catch (StatusRuntimeException ex) {
            logStatusException("saveTrackSessionLink", chatId, link, ex);
            throw mapException(ex, "Failed to save track session link in scrapper", "Invalid link request", null, null);
        }
    }

    @Override
    public void deleteTrackSession(Long chatId) {
        try {
            scrapperServiceBlockingStub.deleteTrackSession(
                    backend.academy.linktracker.grpc.scrapper.TgChatId.newBuilder()
                            .setId(chatId)
                            .build());
        } catch (StatusRuntimeException ex) {
            logStatusException("deleteTrackSession", chatId, null, ex);
            throw mapException(ex, "Failed to delete track session in scrapper", "Invalid chat id", null, null);
        }
    }

    @Override
    public LinkResponse createLink(Long chatId, AddLinkRequest request) {
        try {
            var response = scrapperServiceBlockingStub.addLink(
                    backend.academy.linktracker.grpc.scrapper.AddLinkRequest.newBuilder()
                            .setChatId(chatId)
                            .setLink(request.link())
                            .addAllTags(request.tags() == null ? java.util.List.of() : request.tags())
                            .build());
            return new LinkResponse(response.getId(), response.getUrl(), response.getTagsList());
        } catch (StatusRuntimeException ex) {
            logStatusException("createLink", chatId, request.link(), ex);
            throw mapException(
                    ex,
                    "Failed to create link in scrapper",
                    "Invalid link request",
                    "Chat doesn't exist",
                    "Link already tracked");
        }
    }

    @Override
    public LinkResponse deleteLink(Long chatId, RemoveLinkRequest request) {
        try {
            var response = scrapperServiceBlockingStub.removeLink(
                    backend.academy.linktracker.grpc.scrapper.RemoveLinkRequest.newBuilder()
                            .setChatId(chatId)
                            .setLink(request.link())
                            .build());
            return new LinkResponse(response.getId(), response.getUrl(), response.getTagsList());
        } catch (StatusRuntimeException ex) {
            logStatusException("deleteLink", chatId, request.link(), ex);
            throw mapException(
                    ex,
                    "Failed to delete link in scrapper",
                    "Invalid link request",
                    "Chat or link doesn't exist",
                    null);
        }
    }

    private void logStatusException(String operation, Long chatId, String link, StatusRuntimeException ex) {
        log.atWarn()
                .addKeyValue("operation", operation)
                .addKeyValue("chatId", chatId)
                .addKeyValue("link", link)
                .addKeyValue("grpcStatus", ex.getStatus().getCode().name())
                .addKeyValue("errorMessage", resolveMessage(ex))
                .setCause(ex)
                .log("Scrapper gRPC request failed");
    }

    private RuntimeException mapException(
            StatusRuntimeException ex,
            String defaultMessage,
            String badRequestFallback,
            String notFoundFallback,
            String alreadyExistsFallback) {
        return switch (ex.getStatus().getCode()) {
            case INVALID_ARGUMENT -> new BadRequestException(resolveMessage(ex, badRequestFallback), ex);
            case ALREADY_EXISTS ->
                alreadyExistsFallback != null
                        ? new AlreadyExistsException(resolveMessage(ex, alreadyExistsFallback), ex)
                        : new RequestException(resolveMessage(ex, defaultMessage), ex);
            case NOT_FOUND ->
                notFoundFallback != null
                        ? new NotFoundException(resolveMessage(ex, notFoundFallback), ex)
                        : new RequestException(resolveMessage(ex, defaultMessage), ex);
            case UNAVAILABLE -> new UnavailableException("Scrapper is unavailable", ex);
            default -> new RequestException(defaultMessage, ex);
        };
    }

    private String resolveMessage(StatusRuntimeException ex, String fallback) {
        String description = ex.getStatus().getDescription();
        return description == null || description.isBlank() ? fallback : description;
    }

    private String resolveMessage(StatusRuntimeException ex) {
        return resolveMessage(ex, ex.getMessage());
    }

    private TrackSession toTrackSession(backend.academy.linktracker.grpc.scrapper.TrackSessionResponse response) {
        return new TrackSession(
                response.getChatId(),
                TrackStep.valueOf(response.getStep()),
                response.getLink().isBlank() ? null : response.getLink());
    }
}
