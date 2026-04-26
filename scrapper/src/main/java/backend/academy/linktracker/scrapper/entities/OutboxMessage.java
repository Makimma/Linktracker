package backend.academy.linktracker.scrapper.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Entity
@Table(name = "outbox_message")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class OutboxMessage {

    @Id
    private UUID id;

    @Enumerated(EnumType.STRING)
    @Column(name = "event_type", nullable = false)
    private OutboxEventType eventType;

    @Column(name = "message_key", nullable = false)
    private String messageKey;

    @Column(name = "payload", nullable = false)
    private String payload;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private OutboxMessageStatus status;

    @Column(name = "attempts", nullable = false)
    private int attempts;

    @Column(name = "next_attempt_at", nullable = false)
    private Instant nextAttemptAt;

    @Column(name = "locked_until")
    private Instant lockedUntil;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Column(name = "sent_at")
    private Instant sentAt;

    @Column(name = "last_error")
    private String lastError;

    public OutboxMessage(
            UUID id,
            OutboxEventType eventType,
            String messageKey,
            String payload,
            OutboxMessageStatus status,
            int attempts,
            Instant nextAttemptAt,
            Instant lockedUntil,
            Instant createdAt,
            Instant updatedAt,
            Instant sentAt,
            String lastError) {
        this.id = id;
        this.eventType = eventType;
        this.messageKey = messageKey;
        this.payload = payload;
        this.status = status;
        this.attempts = attempts;
        this.nextAttemptAt = nextAttemptAt;
        this.lockedUntil = lockedUntil;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
        this.sentAt = sentAt;
        this.lastError = lastError;
    }

    public static OutboxMessage linkUpdate(UUID id, String messageKey, String payload, Instant now) {
        return new OutboxMessage(
                id,
                OutboxEventType.LINK_UPDATE,
                messageKey,
                payload,
                OutboxMessageStatus.PENDING,
                0,
                now,
                null,
                now,
                now,
                null,
                null);
    }
}
