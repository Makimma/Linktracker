package backend.academy.linktracker.scrapper.clients.bot;

import backend.academy.linktracker.scrapper.requests.LinkUpdate;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

@Slf4j
@Component
@AllArgsConstructor
public class BotRestClient implements BotClient {

    private final BotRestApi botRestApi;

    @Override
    public boolean sendUpdate(LinkUpdate update) {
        if (!isValid(update)) {
            log.atWarn().addKeyValue("linkUpdate", update).log("Skip bot notification: invalid update payload");
            return false;
        }

        try {
            botRestApi.sendNotifications(update);
            return true;
        } catch (RestClientResponseException ex) {
            log.atWarn()
                    .addKeyValue("linkId", update.id())
                    .addKeyValue("url", update.url())
                    .addKeyValue("chatCount", update.tgChatIds().size())
                    .addKeyValue("status", ex.getStatusCode().value())
                    .addKeyValue("errorMessage", ex.getMessage())
                    .setCause(ex)
                    .log("Bot API returned error status");
            return false;
        } catch (RestClientException ex) {
            log.atWarn()
                    .addKeyValue("linkId", update.id())
                    .addKeyValue("url", update.url())
                    .addKeyValue("chatCount", update.tgChatIds().size())
                    .addKeyValue("errorMessage", ex.getMessage())
                    .setCause(ex)
                    .log("Bot API request failed");
            return false;
        } catch (Exception ex) {
            log.atError()
                    .addKeyValue("linkId", update.id())
                    .addKeyValue("url", update.url())
                    .addKeyValue("chatCount", update.tgChatIds().size())
                    .addKeyValue("errorMessage", ex.getMessage())
                    .setCause(ex)
                    .log("Unexpected error during bot notification");
            return false;
        }
    }

    private boolean isValid(LinkUpdate update) {
        return update != null
                && update.id() != null
                && update.id() > 0
                && update.url() != null
                && !update.url().isBlank()
                && update.description() != null
                && !update.description().isBlank()
                && update.tgChatIds() != null
                && !update.tgChatIds().isEmpty();
    }
}
