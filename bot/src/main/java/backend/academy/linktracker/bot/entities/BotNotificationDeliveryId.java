package backend.academy.linktracker.bot.entities;

import java.io.Serializable;
import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@EqualsAndHashCode
@NoArgsConstructor
@AllArgsConstructor
public class BotNotificationDeliveryId implements Serializable {

    private static final long serialVersionUID = 1L;

    private UUID eventId;
    private Long chatId;
}
