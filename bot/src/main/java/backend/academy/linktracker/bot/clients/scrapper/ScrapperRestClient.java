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
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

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
            throw mapResponseException(
                    ex, "Failed to create chat in scrapper", "Invalid chat id", null, "Chat already exists");
        } catch (RestClientException ex) {
            throw mapRestClientException(ex, "Failed to create chat in scrapper");
        }
    }

    @Override
    public void deleteChat(Long id) {
        try {
            scrapperRestApi.deleteChat(id);
        } catch (RestClientResponseException ex) {
            throw mapResponseException(
                    ex, "Failed to delete chat in scrapper", "Invalid chat id", "Chat doesn't exist", null);
        } catch (RestClientException ex) {
            throw mapRestClientException(ex, "Failed to delete chat in scrapper");
        }
    }

    @Override
    public ListLinksResponse getLinks(Long chatId) {
        try {
            return scrapperRestApi.getLinks(chatId);
        } catch (RestClientResponseException ex) {
            throw mapResponseException(
                    ex, "Failed to get links from scrapper", "Invalid chat id", "Chat doesn't exist", null);
        } catch (RestClientException ex) {
            throw mapRestClientException(ex, "Failed to get links from scrapper");
        }
    }

    @Override
    public boolean chatExists(Long chatId) {
        try {
            return scrapperRestApi.chatExists(chatId).exists();
        } catch (RestClientResponseException ex) {
            int status = ex.getStatusCode().value();

            if (status == 400) {
                throw new BadRequestException("Invalid chat id", ex);
            }

            throw new RequestException(resolveMessage(ex, "Failed to check chat in scrapper"), ex);
        } catch (RestClientException ex) {
            throw mapRestClientException(ex, "Failed to check chat in scrapper");
        }
    }

    @Override
    public TrackSession startTrackSession(Long chatId) {
        try {
            return toTrackSession(scrapperRestApi.startTrackSession(chatId));
        } catch (RestClientResponseException ex) {
            throw mapResponseException(ex, "Failed to start track session in scrapper", "Invalid chat id", null, null);
        } catch (RestClientException ex) {
            throw mapRestClientException(ex, "Failed to start track session in scrapper");
        }
    }

    @Override
    public TrackSession getTrackSession(Long chatId) {
        try {
            return toTrackSession(scrapperRestApi.getTrackSession(chatId));
        } catch (RestClientResponseException ex) {
            throw mapResponseException(
                    ex,
                    "Failed to get track session from scrapper",
                    "Invalid chat id",
                    "Track session doesn't exist",
                    null);
        } catch (RestClientException ex) {
            throw mapRestClientException(ex, "Failed to get track session from scrapper");
        }
    }

    @Override
    public boolean trackSessionExists(Long chatId) {
        try {
            return scrapperRestApi.trackSessionExists(chatId).exists();
        } catch (RestClientResponseException ex) {
            int status = ex.getStatusCode().value();

            if (status == 400) {
                throw new BadRequestException("Invalid chat id", ex);
            }

            throw new RequestException(resolveMessage(ex, "Failed to check track session in scrapper"), ex);
        } catch (RestClientException ex) {
            throw mapRestClientException(ex, "Failed to check track session in scrapper");
        }
    }

    @Override
    public TrackSession saveTrackSessionLink(Long chatId, String link) {
        try {
            return toTrackSession(scrapperRestApi.saveTrackSessionLink(chatId, new SaveTrackSessionLinkRequest(link)));
        } catch (RestClientResponseException ex) {
            throw mapResponseException(
                    ex, "Failed to save track session link in scrapper", "Invalid link request", null, null);
        } catch (RestClientException ex) {
            throw mapRestClientException(ex, "Failed to save track session link in scrapper");
        }
    }

    @Override
    public void deleteTrackSession(Long chatId) {
        try {
            scrapperRestApi.deleteTrackSession(chatId);
        } catch (RestClientResponseException ex) {
            throw mapResponseException(ex, "Failed to delete track session in scrapper", "Invalid chat id", null, null);
        } catch (RestClientException ex) {
            throw mapRestClientException(ex, "Failed to delete track session in scrapper");
        }
    }

    @Override
    public LinkResponse createLink(Long chatId, AddLinkRequest request) {
        try {
            return scrapperRestApi.createLink(chatId, request);
        } catch (RestClientResponseException ex) {
            throw mapResponseException(
                    ex,
                    "Failed to create link in scrapper",
                    "Invalid link request",
                    "Chat doesn't exist",
                    "Link already tracked");
        } catch (RestClientException ex) {
            throw mapRestClientException(ex, "Failed to create link in scrapper");
        }
    }

    @Override
    public LinkResponse deleteLink(Long chatId, RemoveLinkRequest request) {
        try {
            return scrapperRestApi.deleteLink(chatId, request);
        } catch (RestClientResponseException ex) {
            throw mapResponseException(
                    ex,
                    "Failed to delete link in scrapper",
                    "Invalid link request",
                    "Chat or link doesn't exist",
                    null);
        } catch (RestClientException ex) {
            throw mapRestClientException(ex, "Failed to delete link in scrapper");
        }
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
            throw new UnavailableException("Scrapper is unavailable", resourceAccessException);
        }

        throw new RequestException(defaultMessage, ex);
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
