package backend.academy.linktracker.scrapper.responses;

import com.fasterxml.jackson.annotation.JsonProperty;

public record GithubPullRequestMarkerResponse(
        String url,
        @JsonProperty("html_url") String htmlUrl) {}
