package backend.academy.linktracker.bot.updates.scrapper;

import backend.academy.linktracker.bot.requests.AddLinkRequest;
import backend.academy.linktracker.bot.requests.RemoveLinkRequest;
import backend.academy.linktracker.bot.responses.LinkResponse;
import backend.academy.linktracker.bot.responses.ListLinksResponse;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.service.annotation.DeleteExchange;
import org.springframework.web.service.annotation.GetExchange;
import org.springframework.web.service.annotation.HttpExchange;
import org.springframework.web.service.annotation.PostExchange;

@HttpExchange
public interface ScrapperApi {

    @PostExchange("/tg-chat/{id}")
    void createChat(@PathVariable Long id);

    @DeleteExchange("/tg-chat/{id}")
    void deleteChat(@PathVariable Long id);

    @GetExchange("/links")
    ListLinksResponse getLinks(@RequestHeader("Tg-Chat-Id") Long chatId);

    @PostExchange("/links")
    LinkResponse createLink(@RequestHeader("Tg-Chat-Id") Long chatId,
                            @Valid @RequestBody AddLinkRequest request);

    @DeleteExchange("/links")
    LinkResponse deleteLink(@RequestHeader("Tg-Chat-Id") Long chatId,
                            @Valid @RequestBody RemoveLinkRequest request);
}
