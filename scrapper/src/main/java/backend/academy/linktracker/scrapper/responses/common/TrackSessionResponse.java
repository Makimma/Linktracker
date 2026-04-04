package backend.academy.linktracker.scrapper.responses.common;

import backend.academy.linktracker.scrapper.entities.TrackStep;

public record TrackSessionResponse(Long chatId, TrackStep step, String link) {}
