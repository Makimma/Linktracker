package backend.academy.linktracker.scrapper.requests;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.util.List;
import java.util.UUID;
import org.hibernate.validator.constraints.URL;

public record LinkUpdate(
        @NotNull UUID eventId,
        @NotNull @Positive Long id,
        @NotBlank @URL String url,
        @NotBlank String description,
        @NotBlank String author,
        @NotEmpty List<@NotNull Long> tgChatIds) {

    public LinkUpdate(Long id, String url, String description, String author, List<Long> tgChatIds) {
        this(UUID.randomUUID(), id, url, description, author, tgChatIds);
    }
}
