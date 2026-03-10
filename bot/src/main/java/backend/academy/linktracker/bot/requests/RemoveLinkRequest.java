package backend.academy.linktracker.bot.requests;

import jakarta.validation.constraints.NotBlank;
import org.hibernate.validator.constraints.URL;

public record RemoveLinkRequest(
    @NotBlank @URL String link) {
}
