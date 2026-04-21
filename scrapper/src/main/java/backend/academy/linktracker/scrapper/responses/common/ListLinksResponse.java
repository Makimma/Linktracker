package backend.academy.linktracker.scrapper.responses.common;

import java.util.List;

public record ListLinksResponse(List<LinkResponse> links, int size) {}
