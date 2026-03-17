package backend.academy.linktracker.bot.clients.scrapper;

import backend.academy.linktracker.bot.exceptions.AlreadyExistsException;
import backend.academy.linktracker.bot.exceptions.BadRequestException;
import backend.academy.linktracker.bot.exceptions.NotFoundException;
import backend.academy.linktracker.bot.exceptions.RequestException;
import backend.academy.linktracker.bot.exceptions.UnavailableException;
import backend.academy.linktracker.bot.requests.AddLinkRequest;
import backend.academy.linktracker.bot.requests.RemoveLinkRequest;
import backend.academy.linktracker.bot.responses.ApiErrorResponse;
import backend.academy.linktracker.bot.responses.LinkResponse;
import backend.academy.linktracker.bot.responses.ListLinksResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

@Slf4j
@Component
@AllArgsConstructor
public class ScrapperRestClient {

    private final ScrapperRestApi scrapperRestApi;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public void createChat(Long id) {
        try {
            scrapperRestApi.createChat(id);
        } catch (RestClientResponseException ex) {
            throw mapResponseException(ex, "Failed to create chat in scrapper", "Invalid chat id", null, "Chat already exists");
        } catch (RestClientException ex) {
            throw mapRestClientException(ex, "Failed to create chat in scrapper");
        }
    }

    public void deleteChat(Long id) {
        try {
            scrapperRestApi.deleteChat(id);
        } catch (RestClientResponseException ex) {
            throw mapResponseException(ex, "Failed to delete chat in scrapper", "Invalid chat id", "Chat doesn't exist", null);
        } catch (RestClientException ex) {
            throw mapRestClientException(ex, "Failed to delete chat in scrapper");
        }
    }

    public ListLinksResponse getLinks(Long chatId) {
        try {
            return scrapperRestApi.getLinks(chatId);
        } catch (RestClientResponseException ex) {
            throw mapResponseException(ex, "Failed to get links from scrapper", "Invalid chat id", "Chat doesn't exist", null);
        } catch (RestClientException ex) {
            throw mapRestClientException(ex, "Failed to get links from scrapper");
        }
    }

    public boolean chatExists(Long chatId) {
        try {
            scrapperRestApi.getLinks(chatId);
            return true;
        } catch (RestClientResponseException ex) {
            int status = ex.getStatusCode().value();

            if (status == 400) {
                throw new BadRequestException("Invalid chat id", ex);
            }

            if (status == 404) {
                return false;
            }

            throw new RequestException(resolveMessage(ex, "Failed to check chat in scrapper"), ex);
        } catch (RestClientException ex) {
            throw mapRestClientException(ex, "Failed to check chat in scrapper");
        }
    }

    public LinkResponse createLink(Long chatId, AddLinkRequest request) {
        try {
            return scrapperRestApi.createLink(chatId, request);
        } catch (RestClientResponseException ex) {
            throw mapResponseException(
                    ex, "Failed to create link in scrapper", "Invalid link request", "Chat doesn't exist", "Link already tracked");
        } catch (RestClientException ex) {
            throw mapRestClientException(ex, "Failed to create link in scrapper");
        }
    }

    public LinkResponse deleteLink(Long chatId, RemoveLinkRequest request) {
        try {
            return scrapperRestApi.deleteLink(chatId, request);
        } catch (RestClientResponseException ex) {
            throw mapResponseException(ex, "Failed to delete link in scrapper", "Invalid link request", "Chat or link doesn't exist", null);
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
            case 404 -> notFoundFallback != null
                    ? new NotFoundException(resolveMessage(ex, notFoundFallback), ex)
                    : new RequestException(resolveMessage(ex, defaultMessage), ex);
            case 409 -> alreadyExistsFallback != null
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
        } catch (Exception ignored) {
            return fallback;
        }
    }
}
