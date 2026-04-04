package backend.academy.linktracker.scrapper.responses.stackoverflow;

import com.fasterxml.jackson.annotation.JsonProperty;

public record StackExchangeUserResponse(
        @JsonProperty("user_id") Long userId,
        @JsonProperty("display_name") String displayName,
        String link) {}
