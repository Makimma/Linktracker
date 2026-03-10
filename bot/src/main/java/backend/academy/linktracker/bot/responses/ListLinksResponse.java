package backend.academy.linktracker.bot.responses;

import java.util.List;

public record ListLinksResponse(
    List<LinkResponse> links,
    int size) {
}
