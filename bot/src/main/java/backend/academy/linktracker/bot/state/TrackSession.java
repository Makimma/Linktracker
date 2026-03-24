package backend.academy.linktracker.bot.state;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class TrackSession {

    private Long chatId;

    private TrackStep step;

    private String link;
}
