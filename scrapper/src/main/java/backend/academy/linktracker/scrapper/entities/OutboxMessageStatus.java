package backend.academy.linktracker.scrapper.entities;

public enum OutboxMessageStatus {
    PENDING,
    PROCESSING,
    SENT,
    FAILED
}
