package backend.academy.linktracker.scrapper.clients.bot;

import backend.academy.linktracker.scrapper.requests.LinkUpdate;

public interface BotClient {

    void sendUpdate(LinkUpdate update);
}
