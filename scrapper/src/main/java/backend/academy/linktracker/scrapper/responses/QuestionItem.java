package backend.academy.linktracker.scrapper.responses;

import com.fasterxml.jackson.annotation.JsonProperty;

public record QuestionItem(
        @JsonProperty("question_id") Long questionId,
        @JsonProperty("last_activity_date") Long lastActivityDate) {}
