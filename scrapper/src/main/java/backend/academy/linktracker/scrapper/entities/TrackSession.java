package backend.academy.linktracker.scrapper.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.validator.constraints.URL;

@Getter
@Entity
@Table(name = "track_session")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class TrackSession {

    @Id
    @Column(name = "chat_id")
    private Long chatId;

    @Enumerated(EnumType.STRING)
    @Column(name = "step", nullable = false)
    @Setter
    private TrackStep step;

    @URL
    @Column(name = "link_url")
    @Setter
    private String linkUrl;

    public TrackSession(Long chatId, TrackStep step, String linkUrl) {
        this.chatId = chatId;
        this.step = step;
        this.linkUrl = linkUrl;
    }
}
