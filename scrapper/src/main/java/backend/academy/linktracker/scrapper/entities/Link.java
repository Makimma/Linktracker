package backend.academy.linktracker.scrapper.entities;

import java.time.Instant;
import lombok.Getter;
import lombok.Setter;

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
