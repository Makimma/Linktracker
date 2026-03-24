package backend.academy.linktracker.bot.clients.scrapper;

import backend.academy.linktracker.bot.requests.AddLinkRequest;
import backend.academy.linktracker.bot.requests.RemoveLinkRequest;
import backend.academy.linktracker.bot.requests.SaveTrackSessionLinkRequest;
import backend.academy.linktracker.bot.responses.ChatExistsResponse;
import backend.academy.linktracker.bot.responses.LinkResponse;
import backend.academy.linktracker.bot.responses.ListLinksResponse;
import backend.academy.linktracker.bot.responses.TrackSessionExistsResponse;
import backend.academy.linktracker.bot.responses.TrackSessionResponse;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.service.annotation.DeleteExchange;
import org.springframework.web.service.annotation.GetExchange;
import org.springframework.web.service.annotation.HttpExchange;
import org.springframework.web.service.annotation.PostExchange;
import org.springframework.web.service.annotation.PutExchange;

@HttpExchange
public interface ScrapperRestApi {

    @PostExchange("/tg-chat/{id}")
    void createChat(@PathVariable Long id);

    @DeleteExchange("/tg-chat/{id}")
    void deleteChat(@PathVariable Long id);

    @GetExchange("/links")
    ListLinksResponse getLinks(@RequestHeader("Tg-Chat-Id") Long chatId);

    @PostExchange("/links")
    LinkResponse createLink(@RequestHeader("Tg-Chat-Id") Long chatId, @RequestBody AddLinkRequest request);

    @DeleteExchange("/links")
    LinkResponse deleteLink(@RequestHeader("Tg-Chat-Id") Long chatId, @RequestBody RemoveLinkRequest request);

    @GetExchange("/tg-chat/{id}/exists")
    ChatExistsResponse chatExists(@PathVariable Long id);

    @PostExchange("/track-session/{chatId}")
    TrackSessionResponse startTrackSession(@PathVariable Long chatId);

    @GetExchange("/track-session/{chatId}")
    TrackSessionResponse getTrackSession(@PathVariable Long chatId);

    @GetExchange("/track-session/{chatId}/exists")
    TrackSessionExistsResponse trackSessionExists(@PathVariable Long chatId);

    @PutExchange("/track-session/{chatId}/link")
    TrackSessionResponse saveTrackSessionLink(
            @PathVariable Long chatId, @RequestBody SaveTrackSessionLinkRequest request);

    @DeleteExchange("/track-session/{chatId}")
    void deleteTrackSession(@PathVariable Long chatId);
}
