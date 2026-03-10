package backend.academy.linktracker.scrapper.entities;

import lombok.Getter;
import lombok.Setter;
import java.time.Instant;

@Getter
@Setter
public class Link {

    private Long id;

    private String url;

    private Instant lastUpdatedAt;

    public Link(String url, Instant lastUpdatedAt) {
        this.url = url;
        this.lastUpdatedAt = lastUpdatedAt;
    }
}
