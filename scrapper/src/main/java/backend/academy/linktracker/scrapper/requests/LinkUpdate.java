package backend.academy.linktracker.scrapper.requests;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.hibernate.validator.constraints.URL;
import java.util.List;

public record LinkUpdate(
    @NotNull @Positive Long id,
    @NotBlank @URL String url,
    @NotBlank String description,
    @NotEmpty List<@NotNull @Positive Long> telegramChatIds) {
}
