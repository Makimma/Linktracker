package backend.academy.linktracker.bot.dispatcher;

import com.pengrad.telegrambot.model.Update;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@Order(Ordered.LOWEST_PRECEDENCE)
@Slf4j
public class FallbackUpdateHandler implements UpdateHandler {

    @Override
    public boolean supports(Update update) {
        return update != null;
    }

    @Override
    public void handle(Update update) {
        log.atDebug().addKeyValue("updateId", update.updateId()).log("Unsupported update type ignored");
    }
}
