package backend.academy.linktracker.bot.clients.scrapper;

import backend.academy.linktracker.bot.requests.AddLinkRequest;
import backend.academy.linktracker.bot.requests.RemoveLinkRequest;
import backend.academy.linktracker.bot.responses.LinkResponse;
import backend.academy.linktracker.bot.responses.ListLinksResponse;
import backend.academy.linktracker.bot.state.TrackSession;

public interface ScrapperClient {

    void createChat(Long id);

    void deleteChat(Long id);

    ListLinksResponse getLinks(Long chatId);

    boolean chatExists(Long chatId);

    TrackSession startTrackSession(Long chatId);

    TrackSession getTrackSession(Long chatId);

    boolean trackSessionExists(Long chatId);

    TrackSession saveTrackSessionLink(Long chatId, String link);

    void deleteTrackSession(Long chatId);

    LinkResponse createLink(Long chatId, AddLinkRequest request);

    LinkResponse deleteLink(Long chatId, RemoveLinkRequest request);
}
