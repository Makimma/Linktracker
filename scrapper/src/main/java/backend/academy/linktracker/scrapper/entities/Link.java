package backend.academy.linktracker.scrapper.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.validator.constraints.URL;

@Getter
@Entity
@Table(name = "link")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Link {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @URL
    @NotNull
    @Column(name = "url", nullable = false, unique = true)
    private String url;

    @Setter
    @NotNull
    @Column(name = "last_updated_at", nullable = false)
    private Instant lastUpdatedAt;

    public Link(String url, Instant lastUpdatedAt) {
        this.url = url;
        this.lastUpdatedAt = lastUpdatedAt;
    }

    public Link(Long id, String url, Instant lastUpdatedAt) {
        this.id = id;
        this.url = url;
        this.lastUpdatedAt = lastUpdatedAt;
    }
}
