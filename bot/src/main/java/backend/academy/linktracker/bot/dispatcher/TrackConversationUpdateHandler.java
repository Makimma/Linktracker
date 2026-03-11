package backend.academy.linktracker.bot.dispatcher;

import backend.academy.linktracker.bot.clients.TelegramClient;
import backend.academy.linktracker.bot.clients.scrapper.ScrapperGrpcClient;
import backend.academy.linktracker.bot.exceptions.AlreadyExistsException;
import backend.academy.linktracker.bot.exceptions.RequestException;
import backend.academy.linktracker.bot.exceptions.UnavailableException;
import backend.academy.linktracker.bot.requests.AddLinkRequest;
import backend.academy.linktracker.bot.services.TrackSessionService;
import backend.academy.linktracker.bot.state.TrackSession;
import backend.academy.linktracker.bot.state.TrackStep;
import com.pengrad.telegrambot.model.Message;
import com.pengrad.telegrambot.model.Update;
import java.net.URI;
import java.util.Arrays;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Slf4j
@Order(50)
@Component
@AllArgsConstructor
public class TrackConversationUpdateHandler implements UpdateHandler {

    private final TelegramClient telegramClient;
    //    private final ScrapperClient scrapperClient;
    private final ScrapperGrpcClient scrapperClient;
    private final TrackSessionService trackSessionService;
    private final TelegramCommandDispatcher commandDispatcher;

    @Override
    public boolean supports(Update update) {
        if (update == null) {
            return false;
        }

        Message message = update.message();
        if (message == null || message.chat() == null || message.text() == null) {
            return false;
        }

        return trackSessionService.exists(message.chat().id());
    }

    @Override
    public void handle(Update update) {
        Message message = update.message();
        Long chatId = message.chat().id();
        String text = message.text().trim();

        TrackSession session = trackSessionService.findByChatId(chatId).orElse(null);
        if (session == null) {
            return;
        }

        if (text.startsWith("/")) {
            handleCommand(chatId, update, text);
            return;
        }

        if (session.getStep() == TrackStep.WAITING_LINK) {
            handleLink(chatId, text);
            return;
        }

        if (session.getStep() == TrackStep.WAITING_TAGS) {
            handleTags(chatId, session, text);
            return;
        }

        log.atWarn()
                .addKeyValue("chatId", chatId)
                .addKeyValue("step", session.getStep())
                .log("Unknown track session step");
    }

    private void handleCommand(Long chatId, Update update, String text) {
        String token = stripBotName(text.split("\\s+", 2)[0]);

        trackSessionService.cancel(chatId);

        if ("/cancel".equals(token)) {
            telegramClient.sendMessage(chatId, "Отслеживание отменено");
            return;
        }

        telegramClient.sendMessage(chatId, "Отслеживание отменено");
        commandDispatcher.dispatch(update);
    }

    private void handleLink(Long chatId, String text) {
        if (!isValidTrackableUrl(text)) {
            telegramClient.sendMessage(chatId, "Некорректная ссылка. Отправьте корректный URL с http или https");
            return;
        }

        if (isAlreadyTracked(chatId, text)) {
            telegramClient.sendMessage(chatId, "Ссылка уже отслеживается");
            return;
        }

        trackSessionService.saveLink(chatId, text);
        telegramClient.sendMessage(chatId, "Отправьте теги через запятую или '-' чтобы пропустить шаг");
    }

    private void handleTags(Long chatId, TrackSession session, String text) {
        List<String> tags = parseTags(text);

        try {
            scrapperClient.createLink(chatId, new AddLinkRequest(session.getLink(), tags));
            trackSessionService.finish(chatId);
            telegramClient.sendMessage(chatId, "Ссылка добавлена в отслеживание");
        } catch (AlreadyExistsException ex) {
            trackSessionService.finish(chatId);
            telegramClient.sendMessage(chatId, "Ссылка уже отслеживается");
        } catch (RequestException ex) {
            trackSessionService.finish(chatId);
            telegramClient.sendMessage(chatId, ex.getMessage());
        } catch (UnavailableException ex) {
            telegramClient.sendMessage(
                    chatId, "Сервис отслеживания временно недоступен. Попробуйте позже или введите /cancel");
        }
    }

    private List<String> parseTags(String text) {
        if (text.isBlank() || "-".equals(text)) {
            return List.of();
        }

        return Arrays.stream(text.split(","))
                .map(String::trim)
                .filter(tag -> !tag.isBlank())
                .distinct()
                .toList();
    }

    private boolean isValidTrackableUrl(String text) {
        try {
            URI uri = URI.create(text);
            String scheme = uri.getScheme();
            return uri.getHost() != null && ("http".equalsIgnoreCase(scheme) || "https".equalsIgnoreCase(scheme));
        } catch (IllegalArgumentException ex) {
            return false;
        }
    }

    private boolean isAlreadyTracked(Long chatId, String link) {
        try {
            return scrapperClient.getLinks(chatId).links().stream()
                    .anyMatch(existingLink -> link.equals(existingLink.url()));
        } catch (RequestException | UnavailableException ex) {
            log.atWarn()
                    .addKeyValue("chatId", chatId)
                    .addKeyValue("link", link)
                    .setCause(ex)
                    .log("Failed to check tracked links before continuing track flow");
            return false;
        }
    }

    private String stripBotName(String token) {
        int at = token.indexOf('@');
        return at >= 0 ? token.substring(0, at) : token;
    }
}
