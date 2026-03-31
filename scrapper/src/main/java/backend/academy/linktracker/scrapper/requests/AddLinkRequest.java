package backend.academy.linktracker.scrapper.requests;

import jakarta.validation.constraints.NotBlank;
import java.util.List;
import jakarta.validation.constraints.Size;
import org.hibernate.validator.constraints.URL;

public record AddLinkRequest(
    @NotBlank @URL String link,
    List<@NotBlank @Size(max = 64) String> tags) {}
