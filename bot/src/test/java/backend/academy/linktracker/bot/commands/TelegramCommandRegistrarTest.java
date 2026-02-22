package backend.academy.linktracker.bot.commands;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;

import backend.academy.linktracker.bot.updates.TelegramClient;
import com.pengrad.telegrambot.model.BotCommand;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;
import org.springframework.beans.factory.ObjectProvider;

class TelegramCommandRegistrarTest {

    @Test
    void registersSortedCommandsWithoutUnknownCommand() {
        @SuppressWarnings("unchecked")
        ObjectProvider<Command> provider = Mockito.mock(ObjectProvider.class);
        TelegramClient telegramClient = Mockito.mock(TelegramClient.class);
        TelegramCommandRegistrar registrar = new TelegramCommandRegistrar(provider, telegramClient);

        Command startCommand = new StubCommand("/start", "start");
        Command helpCommand = new StubCommand("/help", "help");
        UnknownCommand unknownCommand = new UnknownCommand(telegramClient);
        Mockito.when(provider.stream()).thenReturn(Stream.of(startCommand, unknownCommand, helpCommand));

        registrar.init();

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<BotCommand>> commandsCaptor =
            (ArgumentCaptor<List<BotCommand>>) (ArgumentCaptor<?>) ArgumentCaptor.forClass(List.class);
        verify(telegramClient).setMyCommands(commandsCaptor.capture());
        assertThat(commandsCaptor.getValue())
            .extracting(BotCommand::command)
            .containsExactly("/help", "/start");
    }

    private record StubCommand(String name, String description) implements Command {

        @Override
        public void handle(CommandContext commandContext) {

        }
    }
}
