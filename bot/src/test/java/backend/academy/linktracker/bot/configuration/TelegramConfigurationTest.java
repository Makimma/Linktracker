package backend.academy.linktracker.bot.configuration;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.configureFor;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.stubFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import backend.academy.linktracker.bot.clients.TelegramClient;
import backend.academy.linktracker.bot.properties.TelegramProperties;
import com.github.tomakehurst.wiremock.WireMockServer;
import com.pengrad.telegrambot.TelegramBot;
import java.time.Duration;
import org.junit.jupiter.api.Test;

class TelegramConfigurationTest {

    @Test
    void telegramBot_whenTelegramRespondsLongerThanReadTimeout_thenThrowsTimeoutError() {
        WireMockServer wireMockServer = new WireMockServer(0);
        wireMockServer.start();
        TelegramBot telegramBot = null;

        try {
            configureFor("localhost", wireMockServer.port());
            stubFor(post(urlPathEqualTo("/bottest-token/sendMessage"))
                    .willReturn(aResponse()
                            .withFixedDelay(1_000)
                            .withHeader("Content-Type", "application/json")
                            .withBody("""
                                    {
                                      "ok": true,
                                      "result": {}
                                    }
                                    """)));

            TelegramProperties properties = telegramProperties(wireMockServer.baseUrl());
            telegramBot = new TelegramConfiguration().telegramBot(properties);
            TelegramClient telegramClient = new TelegramClient(telegramBot, properties);
            long startedAt = System.nanoTime();

            assertThatThrownBy(() -> telegramClient.sendMessage(1L, "hello")).isInstanceOf(RuntimeException.class);
            assertThat(Duration.ofNanos(System.nanoTime() - startedAt)).isLessThan(Duration.ofMillis(900));
        } finally {
            if (telegramBot != null) {
                telegramBot.shutdown();
            }
            wireMockServer.stop();
        }
    }

    private static TelegramProperties telegramProperties(String baseUrl) {
        TelegramProperties properties = new TelegramProperties();
        properties.setUrl(baseUrl + "/bot");
        properties.setToken("test-token");
        properties.setConnectTimeout(Duration.ofSeconds(1));
        properties.setReadTimeout(Duration.ofMillis(100));
        return properties;
    }
}
