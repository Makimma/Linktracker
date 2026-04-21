package backend.academy.linktracker.scrapper.responses.stackoverflow;

import com.fasterxml.jackson.annotation.JsonProperty;

public record StackOverflowCommentResponse(
        @JsonProperty("comment_id") Long commentId,
        @JsonProperty("post_id") Long postId,
        @JsonProperty("post_type") String postType,
        String body,
        String link,
        @JsonProperty("creation_date") Long creationDate,
        StackExchangeUserResponse owner) {}
