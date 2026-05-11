package backend.academy.linktracker.bot.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Entity
@Table(name = "bot_notification_delivery")
@IdClass(BotNotificationDeliveryId.class)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class BotNotificationDelivery {

    @Id
    @Column(name = "event_id", nullable = false)
    private UUID eventId;

    @Id
    @Column(name = "chat_id", nullable = false)
    private Long chatId;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private BotNotificationDeliveryStatus status;

    @Column(name = "attempts", nullable = false)
    private int attempts;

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

    public BotNotificationDelivery(
            UUID eventId,
            Long chatId,
            BotNotificationDeliveryStatus status,
            int attempts,
            Instant lockedUntil,
            Instant createdAt,
            Instant updatedAt,
            Instant sentAt,
            String lastError) {
        this.eventId = eventId;
        this.chatId = chatId;
        this.status = status;
        this.attempts = attempts;
        this.lockedUntil = lockedUntil;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
        this.sentAt = sentAt;
        this.lastError = lastError;
    }
}
