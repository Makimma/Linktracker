package backend.academy.linktracker.scrapper.requests;

import jakarta.validation.constraints.NotBlank;

public record SaveTrackSessionLinkRequest(@NotBlank String link) {}
