package backend.academy.linktracker.bot.dispatcher;

import com.pengrad.telegrambot.model.Update;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Component
@Slf4j
@RequiredArgsConstructor
public class TelegramUpdateDispatcher {

    private final List<UpdateHandler> updateHandlers;

    public void dispatch(Update update) {
        UpdateHandler matchedHandler = null;
        for (UpdateHandler handler : updateHandlers) {
            if (handler.supports(update)) {
                matchedHandler = handler;
                break;
            }
        }

        if (matchedHandler != null) {
            matchedHandler.handle(update);
        } else {
            log.atDebug().log("No update handler matched; update ignored");
        }
    }
}
