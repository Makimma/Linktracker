package backend.academy.linktracker.bot.requests;

import jakarta.validation.constraints.NotBlank;

public record SaveTrackSessionLinkRequest(@NotBlank String link) {}
