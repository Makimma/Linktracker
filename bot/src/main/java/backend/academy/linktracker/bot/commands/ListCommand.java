package backend.academy.linktracker.bot.commands;

import backend.academy.linktracker.bot.clients.TelegramClient;
import backend.academy.linktracker.bot.clients.scrapper.ScrapperClient;
import backend.academy.linktracker.bot.exceptions.NotFoundException;
import backend.academy.linktracker.bot.exceptions.RequestException;
import backend.academy.linktracker.bot.exceptions.UnavailableException;
import backend.academy.linktracker.bot.responses.LinkResponse;
import backend.academy.linktracker.bot.responses.ListLinksResponse;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@AllArgsConstructor
public class ListCommand implements Command {

    private final TelegramClient telegramClient;
    private final ScrapperClient scrapperClient;

    @Override
    public String name() {
        return "/list";
    }

    @Override
    public String description() {
        return "Вывести список всех отслеживаемых ссылок";
    }

    @Override
    public void handle(CommandContext commandContext) {
        String tag = commandContext.args().trim();

        try {
            ListLinksResponse response = scrapperClient.getLinks(commandContext.chatId());
            List<LinkResponse> links = filterByTag(response.links(), tag);

            if (links.isEmpty()) {
                telegramClient.sendMessage(commandContext.chatId(), "Нет отслеживаемых ссылок");
                return;
            }

            telegramClient.sendMessage(commandContext.chatId(), formatLinks(links, tag));
        } catch (NotFoundException ex) {
            log.atInfo()
                    .addKeyValue("chatId", commandContext.chatId())
                    .addKeyValue("command", name())
                    .addKeyValue("tag", tagOrNull(tag))
                    .log("Chat was not found in scrapper");

            telegramClient.sendMessage(commandContext.chatId(), ex.getMessage());
        } catch (RequestException ex) {
            log.atWarn()
                    .addKeyValue("chatId", commandContext.chatId())
                    .addKeyValue("command", name())
                    .addKeyValue("tag", tagOrNull(tag))
                    .setCause(ex)
                    .log("Failed to get tracked links from scrapper");

            telegramClient.sendMessage(commandContext.chatId(), ex.getMessage());
        } catch (UnavailableException ex) {
            log.atWarn()
                    .addKeyValue("chatId", commandContext.chatId())
                    .addKeyValue("command", name())
                    .addKeyValue("tag", tagOrNull(tag))
                    .setCause(ex)
                    .log("Scrapper is unavailable while listing tracked links");

            telegramClient.sendMessage(commandContext.chatId(), "Ошибка бота, попробуйте позже ((");
        }
    }

    private String tagOrNull(String tag) {
        return tag.isBlank() ? null : tag;
    }

    private List<LinkResponse> filterByTag(List<LinkResponse> links, String tag) {
        if (tag.isBlank()) {
            return links;
        }

        return links.stream()
                .filter(link -> link.tags() != null && link.tags().contains(tag))
                .toList();
    }

    private String formatLinks(List<LinkResponse> links, String tag) {
        StringBuilder builder = new StringBuilder();
        if (!tag.isBlank()) {
            builder.append("Отслеживаемые ссылки с тегом '").append(tag).append("':\n");
        } else {
            builder.append("Отслеживаемые ссылки:\n");
        }

        for (int i = 0; i < links.size(); i++) {
            LinkResponse link = links.get(i);
            builder.append(i + 1).append(". ").append(link.url());
            if (link.tags() != null && !link.tags().isEmpty()) {
                builder.append(" [").append(String.join(", ", link.tags())).append("]");
            }
            if (i < links.size() - 1) {
                builder.append('\n');
            }
        }
        return builder.toString();
    }
}
