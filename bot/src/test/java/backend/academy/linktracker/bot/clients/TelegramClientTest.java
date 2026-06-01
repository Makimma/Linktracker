package backend.academy.linktracker.bot.clients;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;

import backend.academy.linktracker.bot.properties.TelegramProperties;
import com.pengrad.telegrambot.TelegramBot;
import com.pengrad.telegrambot.model.BotCommand;
import com.pengrad.telegrambot.model.Message;
import com.pengrad.telegrambot.model.Update;
import com.pengrad.telegrambot.request.GetUpdates;
import com.pengrad.telegrambot.request.SendMessage;
import com.pengrad.telegrambot.response.BaseResponse;
import com.pengrad.telegrambot.response.GetUpdatesResponse;
import com.pengrad.telegrambot.response.SendResponse;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;

@SpringJUnitConfig(TelegramClientTest.TestConfig.class)
@TestPropertySource(
        properties = {
            "app.telegram.url=https://api.telegram.org/bot",
            "app.telegram.token=test-token",
            "app.telegram.updates-limit=50",
            "app.telegram.updates-timeout=7s"
        })
class TelegramClientTest {

    private TelegramBot telegramBot;
    private TelegramClient telegramClient;

    @Autowired
    private TelegramProperties properties;

    @BeforeEach
    void setUp() {
        telegramBot = Mockito.mock(TelegramBot.class);
        telegramClient = new TelegramClient(telegramBot, properties);
    }

    @Test
    void getUpdates_whenCalled_thenUsesConfiguredLimitTimeoutAndOffset() {
        Update update = Mockito.mock(Update.class);
        List<Update> updates = List.of(update);
        GetUpdatesResponse response = Mockito.mock(GetUpdatesResponse.class);
        Mockito.when(response.isOk()).thenReturn(true);
        Mockito.when(response.updates()).thenReturn(updates);
        Mockito.when(telegramBot.execute(any(GetUpdates.class))).thenReturn(response);

        List<Update> actual = telegramClient.getUpdates(123);

        assertThat(actual).isSameAs(updates);
        ArgumentCaptor<GetUpdates> captor = ArgumentCaptor.forClass(GetUpdates.class);
        verify(telegramBot).execute(captor.capture());
        assertThat(captor.getValue().getLimit()).isEqualTo(50);
        assertThat(captor.getValue().getTimeoutSeconds()).isEqualTo(7);
        assertThat(captor.getValue().getParameters()).containsEntry("offset", 123);
    }

    @Test
    void sendMessage_whenCalled_thenDelegatesToTelegramBot() {
        Message expectedMessage = Mockito.mock(Message.class);
        SendResponse response = Mockito.mock(SendResponse.class);
        Mockito.when(response.isOk()).thenReturn(true);
        Mockito.when(response.message()).thenReturn(expectedMessage);
        Mockito.when(telegramBot.execute(any(SendMessage.class))).thenReturn(response);

        Message actual = telegramClient.sendMessage(42L, "hello");

        assertThat(actual).isSameAs(expectedMessage);
        ArgumentCaptor<SendMessage> captor = ArgumentCaptor.forClass(SendMessage.class);
        verify(telegramBot).execute(captor.capture());
        assertThat(captor.getValue().getParameters().get("chat_id").toString()).isEqualTo("42");
        assertThat(captor.getValue().getParameters().get("text")).isEqualTo("hello");
    }

    @Test
    void setMyCommands_whenTelegramApiReturnsOk_thenReturnsTrue() {
        BaseResponse response = Mockito.mock(BaseResponse.class);
        Mockito.when(response.isOk()).thenReturn(true);
        Mockito.when(telegramBot.execute(any(com.pengrad.telegrambot.request.SetMyCommands.class)))
                .thenReturn(response);

        Boolean result = telegramClient.setMyCommands(List.of(new BotCommand("/start", "Start")));

        assertThat(result).isTrue();
    }

    @Test
    void sendMessage_whenTelegramApiReturnsError_thenThrowsException() {
        SendResponse response = Mockito.mock(SendResponse.class);
        Mockito.when(response.isOk()).thenReturn(false);
        Mockito.when(response.description()).thenReturn("Bad Request");
        Mockito.when(telegramBot.execute(any(SendMessage.class))).thenReturn(response);

        assertThatThrownBy(() -> telegramClient.sendMessage(1L, "test"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Bad Request");
    }

    @TestConfiguration
    @EnableConfigurationProperties(TelegramProperties.class)
    static class TestConfig {}
}
