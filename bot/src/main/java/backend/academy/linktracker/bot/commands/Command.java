package backend.academy.linktracker.bot.commands;

public interface Command {
    String name();

    String description();

    void handle(CommandContext commandContext);
}
