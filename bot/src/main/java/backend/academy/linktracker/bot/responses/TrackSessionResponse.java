package backend.academy.linktracker.bot.responses;

import backend.academy.linktracker.bot.state.TrackStep;

public record TrackSessionResponse(Long chatId, TrackStep step, String link) {}
