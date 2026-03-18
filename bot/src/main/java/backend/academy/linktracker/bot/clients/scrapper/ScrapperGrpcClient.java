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
import backend.academy.linktracker.grpc.scrapper.ScrapperServiceGrpc;
import io.grpc.StatusRuntimeException;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Component;

@Component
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
            throw mapException(ex, "Failed to get links from scrapper", "Invalid chat id", "Chat doesn't exist", null);
        }
    }

    @Override
    public boolean chatExists(Long chatId) {
        try {
            scrapperServiceBlockingStub.getLinks(backend.academy.linktracker.grpc.scrapper.GetLinksRequest.newBuilder()
                    .setChatId(chatId)
                    .build());
            return true;
        } catch (StatusRuntimeException ex) {
            return switch (ex.getStatus().getCode()) {
                case NOT_FOUND -> false;
                case INVALID_ARGUMENT -> throw new BadRequestException("Invalid chat id", ex);
                case UNAVAILABLE -> throw new UnavailableException("Scrapper is unavailable", ex);
                default -> throw new RequestException("Failed to check chat in scrapper", ex);
            };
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
            throw mapException(
                    ex, "Failed to create link in scrapper", "Invalid link request", "Chat doesn't exist", "Link already tracked");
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
            throw mapException(ex, "Failed to delete link in scrapper", "Invalid link request", "Chat or link doesn't exist", null);
        }
    }

    private RuntimeException mapException(
            StatusRuntimeException ex,
            String defaultMessage,
            String badRequestFallback,
            String notFoundFallback,
            String alreadyExistsFallback) {
        return switch (ex.getStatus().getCode()) {
            case INVALID_ARGUMENT -> new BadRequestException(resolveMessage(ex, badRequestFallback), ex);
            case ALREADY_EXISTS -> alreadyExistsFallback != null
                    ? new AlreadyExistsException(resolveMessage(ex, alreadyExistsFallback), ex)
                    : new RequestException(resolveMessage(ex, defaultMessage), ex);
            case NOT_FOUND -> notFoundFallback != null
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
}
