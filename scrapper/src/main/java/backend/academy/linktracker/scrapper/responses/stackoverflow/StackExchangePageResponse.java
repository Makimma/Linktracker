package backend.academy.linktracker.scrapper.responses.stackoverflow;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

public record StackExchangePageResponse<T>(
        List<T> items,
        @JsonProperty("has_more") Boolean hasMore,
        @JsonProperty("quota_max") Integer quotaMax,
        @JsonProperty("quota_remaining") Integer quotaRemaining,
        Integer backoff) {}
