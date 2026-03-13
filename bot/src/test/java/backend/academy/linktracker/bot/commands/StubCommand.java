package backend.academy.linktracker.bot.commands;

public record StubCommand(String name, String description) implements Command {
    @Override
    public void handle(CommandContext commandContext) {}
}
