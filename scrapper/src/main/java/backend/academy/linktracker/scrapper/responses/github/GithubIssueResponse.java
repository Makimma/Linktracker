package backend.academy.linktracker.scrapper.responses.github;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.Instant;

public record GithubIssueResponse(
        Long id,
        Long number,
        String title,
        String body,
        @JsonProperty("html_url") String htmlUrl,
        @JsonProperty("created_at") Instant createdAt,
        @JsonProperty("updated_at") Instant updatedAt,
        GithubUserResponse user,
        @JsonProperty("pull_request") GithubPullRequestMarkerResponse pullRequest) {}
