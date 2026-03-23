package backend.academy.linktracker.scrapper.clients.bot;

import backend.academy.linktracker.scrapper.requests.LinkUpdate;
import backend.academy.linktracker.scrapper.responses.ApiErrorResponse;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

@Slf4j
@Component
@ConditionalOnProperty(
    prefix = "app.bot-client",
    name = "transport",
    havingValue = "rest",
    matchIfMissing = true)
@AllArgsConstructor
public class BotRestClient implements BotClient {

    private final BotRestApi botRestApi;
    private final ObjectMapper objectMapper;

    @Override
    public boolean sendUpdate(LinkUpdate update) {
        try {
            botRestApi.sendNotifications(update);
            return true;
        } catch (RestClientResponseException ex) {
            logResponseException(update, ex);
            return false;
        } catch (RestClientException ex) {
            logRestClientException(update, ex);
            return false;
        } catch (Exception ex) {
            logUnexpectedException(update, ex);
            return false;
        }
    }

    private void logResponseException(LinkUpdate update, RestClientResponseException ex) {
        log.atWarn()
                .addKeyValue("linkId", update.id())
                .addKeyValue("url", update.url())
                .addKeyValue("chatCount", update.tgChatIds().size())
                .addKeyValue("status", ex.getStatusCode().value())
                .addKeyValue("errorMessage", resolveMessage(ex))
                .setCause(ex)
                .log("Bot API returned error status");
    }

    private void logRestClientException(LinkUpdate update, RestClientException ex) {
        log.atWarn()
                .addKeyValue("linkId", update.id())
                .addKeyValue("url", update.url())
                .addKeyValue("chatCount", update.tgChatIds().size())
                .addKeyValue("errorMessage", ex.getMessage())
                .setCause(ex)
                .log("Bot API request failed");
    }

    private void logUnexpectedException(LinkUpdate update, Exception ex) {
        log.atError()
                .addKeyValue("linkId", update.id())
                .addKeyValue("url", update.url())
                .addKeyValue("chatCount", update.tgChatIds().size())
                .addKeyValue("errorMessage", ex.getMessage())
                .setCause(ex)
                .log("Unexpected error during bot notification");
    }

    private String resolveMessage(RestClientResponseException ex) {
        String responseBody = ex.getResponseBodyAsString();
        if (responseBody.isBlank()) {
            return ex.getMessage();
        }

        try {
            ApiErrorResponse response = objectMapper.readValue(responseBody, ApiErrorResponse.class);
            String message = response.exceptionMessage();
            return message == null || message.isBlank() ? ex.getMessage() : message;
        } catch (JsonProcessingException ignored) {
            return ex.getMessage();
        }
    }
}
