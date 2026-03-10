package backend.academy.linktracker.scrapper.requests;

import jakarta.validation.constraints.NotBlank;
import org.hibernate.validator.constraints.URL;
import java.util.List;

public record AddLinkRequest(
    @NotBlank @URL String link,
    List<@NotBlank String> tags) {
}
