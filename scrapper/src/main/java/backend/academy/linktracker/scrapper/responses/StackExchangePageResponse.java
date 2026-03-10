package backend.academy.linktracker.scrapper.responses;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

public record StackExchangePageResponse<T>(
    List<T> items,
    @JsonProperty("has_more") Boolean hasMore) {
}
