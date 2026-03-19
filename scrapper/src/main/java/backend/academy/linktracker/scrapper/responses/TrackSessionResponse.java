package backend.academy.linktracker.scrapper.responses;

import backend.academy.linktracker.scrapper.entities.TrackStep;

public record TrackSessionResponse(Long chatId, TrackStep step, String link) {}
