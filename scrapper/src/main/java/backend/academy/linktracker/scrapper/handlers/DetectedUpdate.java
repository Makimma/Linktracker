package backend.academy.linktracker.scrapper.handlers;

import java.time.Instant;

public record DetectedUpdate(Instant updateTime, String title, String author, String preview, String url) {}
