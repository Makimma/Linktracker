package backend.academy.linktracker.bot.dispatcher;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import backend.academy.linktracker.bot.commands.Command;
import backend.academy.linktracker.bot.commands.CommandContext;
import backend.academy.linktracker.bot.commands.UnknownCommand;
import com.pengrad.telegrambot.model.Chat;
import com.pengrad.telegrambot.model.Message;
import com.pengrad.telegrambot.model.MessageEntity;
import com.pengrad.telegrambot.model.Update;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

class TelegramCommandDispatcherTest {

    @Test
    void dispatchesKnownCommandWithArgs() {
        Command start = command("/start");
        DispatcherFixture fixture = dispatcherFixture(start);

        Update update = textUpdate("/start first second", 42L, null);
        fixture.dispatcher().dispatch(update);

        verify(start)
                .handle(argThat(commandContext -> commandContext.chatId().equals(42L)
                        && commandContext.args().equals("first second")));
        verify(fixture.unknown(), never()).handle(any(CommandContext.class));
    }

    @Test
    void dispatchesKnownCommandWithBotNameWithoutEntities() {
        Command help = command("/help");
        DispatcherFixture fixture = dispatcherFixture(help);

        Update update = textUpdate("/help@TestBot arg1 arg2", 77L, null);
        fixture.dispatcher().dispatch(update);

        verify(help)
                .handle(argThat(commandContext -> commandContext.chatId().equals(77L)
                        && commandContext.args().equals("arg1 arg2")));
        verify(fixture.unknown(), never()).handle(any(CommandContext.class));
    }

    @Test
    void dispatchesKnownCommandWithBotNameAndCommandEntity() {
        Command help = command("/help");
        DispatcherFixture fixture = dispatcherFixture(help);

        MessageEntity commandEntity = mock(MessageEntity.class);
        Mockito.when(commandEntity.type()).thenReturn(MessageEntity.Type.bot_command);
        Mockito.when(commandEntity.offset()).thenReturn(0);
        Mockito.when(commandEntity.length()).thenReturn("/help@TestBot".length());

        Update update = textUpdate("/help@TestBot arg", 12L, new MessageEntity[] {commandEntity});
        fixture.dispatcher().dispatch(update);

        verify(help)
                .handle(argThat(commandContext -> commandContext.chatId().equals(12L)
                        && commandContext.args().equals("arg")));
        verify(fixture.unknown(), never()).handle(any(CommandContext.class));
    }

    @Test
    void dispatchesUnknownCommandForMissingToken() {
        Command start = command("/start");
        DispatcherFixture fixture = dispatcherFixture(start);

        Update update = textUpdate("/missing anything", 100L, null);
        fixture.dispatcher().dispatch(update);

        verify(fixture.unknown())
                .handle(argThat(commandContext -> commandContext.chatId().equals(100L)
                        && commandContext.args().equals("anything")));
        verify(start, never()).handle(any(CommandContext.class));
    }

    @Test
    void fallsBackToUnknownWhenNoBotCommandEntityAtOffsetZero() {
        Command start = command("/start");
        DispatcherFixture fixture = dispatcherFixture(start);

        MessageEntity boldEntity = mock(MessageEntity.class);
        Mockito.when(boldEntity.type()).thenReturn(MessageEntity.Type.bold);
        Mockito.when(boldEntity.offset()).thenReturn(0);
        Mockito.when(boldEntity.length()).thenReturn(6);

        Update update = textUpdate("/start text", 200L, new MessageEntity[] {boldEntity});
        fixture.dispatcher().dispatch(update);

        verify(fixture.unknown())
                .handle(argThat(commandContext -> commandContext.chatId().equals(200L)
                        && commandContext.args().isEmpty()));
        verify(start, never()).handle(any(CommandContext.class));
    }

    @Test
    void ignoresMessageWithoutCommandPrefix() {
        Command start = command("/start");
        DispatcherFixture fixture = dispatcherFixture(start);

        fixture.dispatcher().dispatch(textUpdate("just text", 9L, null));

        verify(start, never()).handle(any(CommandContext.class));
        verify(fixture.unknown(), never()).handle(any(CommandContext.class));
    }

    @Test
    void ignoresNullMessageOrText() {
        Command start = command("/start");
        DispatcherFixture fixture = dispatcherFixture(start);

        Update noMessage = mock(Update.class);
        Mockito.when(noMessage.message()).thenReturn(null);

        Update nullText = mock(Update.class);
        Message message = mock(Message.class);
        Mockito.when(message.text()).thenReturn(null);
        Mockito.when(nullText.message()).thenReturn(message);

        fixture.dispatcher().dispatch(noMessage);
        fixture.dispatcher().dispatch(nullText);

        verify(start, never()).handle(any(CommandContext.class));
        verify(fixture.unknown(), never()).handle(any(CommandContext.class));
    }

    @Test
    void throwsOnDuplicateCommandNames() {
        Command first = command("/start");
        Command second = command("/start");
        UnknownCommand unknown = unknown();

        assertThatThrownBy(() -> new TelegramCommandDispatcher(List.of(first, second, unknown), unknown))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Duplicate command name: /start");
    }

    private static Command command(String name) {
        Command command = mock(Command.class);
        Mockito.when(command.name()).thenReturn(name);
        Mockito.when(command.description()).thenReturn("desc");
        return command;
    }

    private static UnknownCommand unknown() {
        UnknownCommand unknownCommand = mock(UnknownCommand.class);
        Mockito.when(unknownCommand.name()).thenReturn("__unknown__");
        return unknownCommand;
    }

    private static DispatcherFixture dispatcherFixture(Command... commands) {
        UnknownCommand unknown = unknown();
        List<Command> registeredCommands = new ArrayList<>(List.of(commands));
        registeredCommands.add(unknown);
        TelegramCommandDispatcher dispatcher = new TelegramCommandDispatcher(registeredCommands, unknown);
        return new DispatcherFixture(dispatcher, unknown);
    }

    private static Update textUpdate(String text, Long chatId, MessageEntity[] entities) {
        Update update = mock(Update.class);
        Message message = mock(Message.class);
        Chat chat = mock(Chat.class);

        Mockito.when(update.message()).thenReturn(message);
        Mockito.when(message.text()).thenReturn(text);
        Mockito.when(message.chat()).thenReturn(chat);
        Mockito.when(chat.id()).thenReturn(chatId);
        Mockito.when(message.entities()).thenReturn(entities);

        return update;
    }

    private record DispatcherFixture(TelegramCommandDispatcher dispatcher, UnknownCommand unknown) {}
}
