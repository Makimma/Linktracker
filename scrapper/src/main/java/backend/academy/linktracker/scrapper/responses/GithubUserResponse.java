package backend.academy.linktracker.scrapper.responses;

import com.fasterxml.jackson.annotation.JsonProperty;

public record GithubUserResponse(
        String login,
        @JsonProperty("html_url") String htmlUrl) {}
