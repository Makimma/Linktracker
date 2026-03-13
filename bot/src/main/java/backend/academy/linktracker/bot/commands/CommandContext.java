package backend.academy.linktracker.bot.commands;

import java.util.Objects;

public record CommandContext(Long chatId, String args) {
    public CommandContext {
        Objects.requireNonNull(chatId, "CommandContext.chatId must not be null");
        args = (args == null) ? "" : args;
    }
}
