package backend.academy.linktracker.scrapper.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Entity
@Table(name = "telegram_chat")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class TelegramChat {
    @Id
    @Column(name = "chat_id")
    private Long chatId;

    public TelegramChat(Long chatId) {
        this.chatId = chatId;
    }
}
