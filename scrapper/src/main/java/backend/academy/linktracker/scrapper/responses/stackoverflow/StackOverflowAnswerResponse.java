package backend.academy.linktracker.scrapper.responses.stackoverflow;

import com.fasterxml.jackson.annotation.JsonProperty;

public record StackOverflowAnswerResponse(
        @JsonProperty("answer_id") Long answerId,
        @JsonProperty("question_id") Long questionId,
        String title,
        String body,
        String link,
        @JsonProperty("creation_date") Long creationDate,
        @JsonProperty("last_activity_date") Long lastActivityDate,
        StackExchangeUserResponse owner) {}
