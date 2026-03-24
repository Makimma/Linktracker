package backend.academy.linktracker.scrapper.responses;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

public record ApiErrorResponse(
        String description,
        String code,
        String exceptionName,
        String exceptionMessage,
        @JsonProperty("stacktrace") List<String> stackTrace) {}
