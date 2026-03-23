package backend.academy.linktracker.bot.clients.scrapper;

import backend.academy.linktracker.bot.exceptions.AlreadyExistsException;
import backend.academy.linktracker.bot.exceptions.BadRequestException;
import backend.academy.linktracker.bot.exceptions.NotFoundException;
import backend.academy.linktracker.bot.exceptions.RequestException;
import backend.academy.linktracker.bot.exceptions.UnavailableException;
import backend.academy.linktracker.bot.requests.AddLinkRequest;
import backend.academy.linktracker.bot.requests.RemoveLinkRequest;
import backend.academy.linktracker.bot.requests.SaveTrackSessionLinkRequest;
import backend.academy.linktracker.bot.responses.ApiErrorResponse;
import backend.academy.linktracker.bot.responses.LinkResponse;
import backend.academy.linktracker.bot.responses.ListLinksResponse;
import backend.academy.linktracker.bot.state.TrackSession;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

@Slf4j
@Component
@ConditionalOnProperty(
        prefix = "app.scrapper-client",
        name = "transport",
        havingValue = "rest",
        matchIfMissing = true)
@AllArgsConstructor
public class ScrapperRestClient implements ScrapperClient {

    private final ScrapperRestApi scrapperRestApi;
    private final ObjectMapper objectMapper;

    @Override
    public void createChat(Long id) {
        try {
            scrapperRestApi.createChat(id);
        } catch (RestClientResponseException ex) {
            logResponseException("createChat", id, null, ex);
            throw mapResponseException(
                    ex, "Failed to create chat in scrapper", "Invalid chat id", null, "Chat already exists");
        } catch (RestClientException ex) {
            logRestClientException("createChat", id, null, ex);
            throw mapRestClientException(ex, "Failed to create chat in scrapper");
        }
    }

    @Override
    public void deleteChat(Long id) {
        try {
            scrapperRestApi.deleteChat(id);
        } catch (RestClientResponseException ex) {
            logResponseException("deleteChat", id, null, ex);
            throw mapResponseException(
                    ex, "Failed to delete chat in scrapper", "Invalid chat id", "Chat doesn't exist", null);
        } catch (RestClientException ex) {
            logRestClientException("deleteChat", id, null, ex);
            throw mapRestClientException(ex, "Failed to delete chat in scrapper");
        }
    }

    @Override
    public ListLinksResponse getLinks(Long chatId) {
        try {
            return scrapperRestApi.getLinks(chatId);
        } catch (RestClientResponseException ex) {
            logResponseException("getLinks", chatId, null, ex);
            throw mapResponseException(
                    ex, "Failed to get links from scrapper", "Invalid chat id", "Chat doesn't exist", null);
        } catch (RestClientException ex) {
            logRestClientException("getLinks", chatId, null, ex);
            throw mapRestClientException(ex, "Failed to get links from scrapper");
        }
    }

    @Override
    public boolean chatExists(Long chatId) {
        try {
            return scrapperRestApi.chatExists(chatId).exists();
        } catch (RestClientResponseException ex) {
            logResponseException("chatExists", chatId, null, ex);
            int status = ex.getStatusCode().value();

            if (status == 400) {
                throw new BadRequestException("Invalid chat id", ex);
            }

            throw new RequestException(resolveMessage(ex, "Failed to check chat in scrapper"), ex);
        } catch (RestClientException ex) {
            logRestClientException("chatExists", chatId, null, ex);
            throw mapRestClientException(ex, "Failed to check chat in scrapper");
        }
    }

    @Override
    public TrackSession startTrackSession(Long chatId) {
        try {
            return toTrackSession(scrapperRestApi.startTrackSession(chatId));
        } catch (RestClientResponseException ex) {
            logResponseException("startTrackSession", chatId, null, ex);
            throw mapResponseException(ex, "Failed to start track session in scrapper", "Invalid chat id", null, null);
        } catch (RestClientException ex) {
            logRestClientException("startTrackSession", chatId, null, ex);
            throw mapRestClientException(ex, "Failed to start track session in scrapper");
        }
    }

    @Override
    public TrackSession getTrackSession(Long chatId) {
        try {
            return toTrackSession(scrapperRestApi.getTrackSession(chatId));
        } catch (RestClientResponseException ex) {
            logResponseException("getTrackSession", chatId, null, ex);
            throw mapResponseException(
                    ex,
                    "Failed to get track session from scrapper",
                    "Invalid chat id",
                    "Track session doesn't exist",
                    null);
        } catch (RestClientException ex) {
            logRestClientException("getTrackSession", chatId, null, ex);
            throw mapRestClientException(ex, "Failed to get track session from scrapper");
        }
    }

    @Override
    public boolean trackSessionExists(Long chatId) {
        try {
            return scrapperRestApi.trackSessionExists(chatId).exists();
        } catch (RestClientResponseException ex) {
            logResponseException("trackSessionExists", chatId, null, ex);
            int status = ex.getStatusCode().value();

            if (status == 400) {
                throw new BadRequestException("Invalid chat id", ex);
            }

            throw new RequestException(resolveMessage(ex, "Failed to check track session in scrapper"), ex);
        } catch (RestClientException ex) {
            logRestClientException("trackSessionExists", chatId, null, ex);
            throw mapRestClientException(ex, "Failed to check track session in scrapper");
        }
    }

    @Override
    public TrackSession saveTrackSessionLink(Long chatId, String link) {
        try {
            return toTrackSession(scrapperRestApi.saveTrackSessionLink(chatId, new SaveTrackSessionLinkRequest(link)));
        } catch (RestClientResponseException ex) {
            logResponseException("saveTrackSessionLink", chatId, link, ex);
            throw mapResponseException(
                    ex, "Failed to save track session link in scrapper", "Invalid link request", null, null);
        } catch (RestClientException ex) {
            logRestClientException("saveTrackSessionLink", chatId, link, ex);
            throw mapRestClientException(ex, "Failed to save track session link in scrapper");
        }
    }

    @Override
    public void deleteTrackSession(Long chatId) {
        try {
            scrapperRestApi.deleteTrackSession(chatId);
        } catch (RestClientResponseException ex) {
            logResponseException("deleteTrackSession", chatId, null, ex);
            throw mapResponseException(ex, "Failed to delete track session in scrapper", "Invalid chat id", null, null);
        } catch (RestClientException ex) {
            logRestClientException("deleteTrackSession", chatId, null, ex);
            throw mapRestClientException(ex, "Failed to delete track session in scrapper");
        }
    }

    @Override
    public LinkResponse createLink(Long chatId, AddLinkRequest request) {
        try {
            return scrapperRestApi.createLink(chatId, request);
        } catch (RestClientResponseException ex) {
            logResponseException("createLink", chatId, request.link(), ex);
            throw mapResponseException(
                    ex,
                    "Failed to create link in scrapper",
                    "Invalid link request",
                    "Chat doesn't exist",
                    "Link already tracked");
        } catch (RestClientException ex) {
            logRestClientException("createLink", chatId, request.link(), ex);
            throw mapRestClientException(ex, "Failed to create link in scrapper");
        }
    }

    @Override
    public LinkResponse deleteLink(Long chatId, RemoveLinkRequest request) {
        try {
            return scrapperRestApi.deleteLink(chatId, request);
        } catch (RestClientResponseException ex) {
            logResponseException("deleteLink", chatId, request.link(), ex);
            throw mapResponseException(
                    ex,
                    "Failed to delete link in scrapper",
                    "Invalid link request",
                    "Chat or link doesn't exist",
                    null);
        } catch (RestClientException ex) {
            logRestClientException("deleteLink", chatId, request.link(), ex);
            throw mapRestClientException(ex, "Failed to delete link in scrapper");
        }
    }

    private void logResponseException(String operation, Long chatId, String link, RestClientResponseException ex) {
        log.atWarn()
                .addKeyValue("operation", operation)
                .addKeyValue("chatId", chatId)
                .addKeyValue("link", link)
                .addKeyValue("status", ex.getStatusCode().value())
                .addKeyValue("errorMessage", resolveMessage(ex))
                .setCause(ex)
                .log("Scrapper API returned error status");
    }

    private void logRestClientException(String operation, Long chatId, String link, RestClientException ex) {
        log.atWarn()
                .addKeyValue("operation", operation)
                .addKeyValue("chatId", chatId)
                .addKeyValue("link", link)
                .addKeyValue("errorMessage", ex.getMessage())
                .setCause(ex)
                .log("Scrapper API request failed");
    }

    private RuntimeException mapResponseException(
            RestClientResponseException ex,
            String defaultMessage,
            String badRequestFallback,
            String notFoundFallback,
            String alreadyExistsFallback) {
        int status = ex.getStatusCode().value();
        return switch (status) {
            case 400 -> new BadRequestException(resolveMessage(ex, badRequestFallback), ex);
            case 404 ->
                notFoundFallback != null
                        ? new NotFoundException(resolveMessage(ex, notFoundFallback), ex)
                        : new RequestException(resolveMessage(ex, defaultMessage), ex);
            case 409 ->
                alreadyExistsFallback != null
                        ? new AlreadyExistsException(resolveMessage(ex, alreadyExistsFallback), ex)
                        : new RequestException(resolveMessage(ex, defaultMessage), ex);
            default -> new RequestException(resolveMessage(ex, defaultMessage), ex);
        };
    }

    private RuntimeException mapRestClientException(RestClientException ex, String defaultMessage) {
        if (ex instanceof ResourceAccessException resourceAccessException) {
            return new UnavailableException("Scrapper is unavailable", resourceAccessException);
        }

        return new RequestException(defaultMessage, ex);
    }

    private String resolveMessage(RestClientResponseException ex) {
        return resolveMessage(ex, ex.getMessage());
    }

    private String resolveMessage(RestClientResponseException ex, String fallback) {
        String responseBody = ex.getResponseBodyAsString();
        if (responseBody.isBlank()) {
            return fallback;
        }

        try {
            ApiErrorResponse response = objectMapper.readValue(responseBody, ApiErrorResponse.class);
            String message = response.exceptionMessage();
            return message == null || message.isBlank() ? fallback : message;
        } catch (JsonProcessingException ignored) {
            return fallback;
        }
    }

    private TrackSession toTrackSession(backend.academy.linktracker.bot.responses.TrackSessionResponse response) {
        return new TrackSession(response.chatId(), response.step(), response.link());
    }
}
