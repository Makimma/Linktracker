package backend.academy.linktracker.scrapper.clients.bot;

import backend.academy.linktracker.scrapper.requests.LinkUpdate;

public interface BotClient {

    boolean sendUpdate(LinkUpdate update);
}
