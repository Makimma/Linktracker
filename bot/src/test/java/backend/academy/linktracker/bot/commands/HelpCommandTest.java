package backend.academy.linktracker.bot.commands;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;

import backend.academy.linktracker.bot.updates.TelegramClient;
import java.util.Arrays;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;
import org.springframework.beans.factory.ObjectProvider;

class HelpCommandTest {

    @Test
    void sendsSortedKnownCommandsWithoutUnknown() {
        TelegramClient telegramClient = Mockito.mock(TelegramClient.class);
        @SuppressWarnings("unchecked")
        ObjectProvider<Command> provider = Mockito.mock(ObjectProvider.class);
        HelpCommand helpCommand = new HelpCommand(telegramClient, provider);
        Command startCommand = new StubCommand("/start", "start");
        UnknownCommand unknownCommand = new UnknownCommand(telegramClient);

        Mockito.when(provider.stream()).thenReturn(Stream.of(startCommand, helpCommand, unknownCommand));

        helpCommand.handle(new CommandContext(303L, ""));

        ArgumentCaptor<String> messageCaptor = ArgumentCaptor.forClass(String.class);
        verify(telegramClient).sendMessage(eq(303L), messageCaptor.capture());

        String[] lines = messageCaptor.getValue().split("\\R");
        assertThat(lines).hasSize(2);
        assertThat(lines[0]).startsWith("/help");
        assertThat(lines[1]).startsWith("/start");
        assertThat(Arrays.stream(lines).noneMatch(line -> line.contains("__unknown__")))
                .isTrue();
    }

    private record StubCommand(String name, String description) implements Command {
        @Override
        public void handle(CommandContext commandContext) {}
    }
}
