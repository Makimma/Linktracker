package backend.academy.linktracker.bot.commands;

import java.util.Objects;

public record CommandContext(Long chatId, String args) {
    public CommandContext {
        Objects.requireNonNull(chatId, "chatId");
        args = (args == null) ? "" : args;
    }
}
