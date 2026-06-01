package backend.academy.linktracker.bot.configuration;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.configureFor;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.reset;
import static com.github.tomakehurst.wiremock.client.WireMock.stubFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import backend.academy.linktracker.bot.clients.TelegramClient;
import backend.academy.linktracker.bot.properties.TelegramProperties;
import com.github.tomakehurst.wiremock.WireMockServer;
import com.pengrad.telegrambot.TelegramBot;
import java.time.Duration;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

@SpringJUnitConfig(TelegramConfigurationTest.TestConfig.class)
class TelegramConfigurationTest {

    private static final WireMockServer wireMockServer = new WireMockServer(0);

    static {
        wireMockServer.start();
    }

    @Autowired
    private TelegramProperties properties;

    @AfterAll
    static void stopWireMock() {
        wireMockServer.stop();
    }

    @DynamicPropertySource
    static void telegramProperties(DynamicPropertyRegistry registry) {
        registry.add("app.telegram.url", () -> wireMockServer.baseUrl() + "/bot");
        registry.add("app.telegram.token", () -> "test-token");
        registry.add("app.telegram.connect-timeout", () -> "1s");
        registry.add("app.telegram.read-timeout", () -> "1s");
    }

    @BeforeEach
    void setUp() {
        configureFor("localhost", wireMockServer.port());
        reset();
    }

    @Test
    void telegramBot_whenTelegramRespondsLongerThanReadTimeout_thenThrowsTimeoutError() {
        stubFor(post(urlPathEqualTo("/bottest-token/sendMessage"))
                .willReturn(aResponse()
                        .withFixedDelay(2_000)
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                                {
                                  "ok": true,
                                  "result": {}
                                }
                                """)));

        TelegramBot telegramBot = null;

        try {
            telegramBot = new TelegramConfiguration().telegramBot(properties);
            TelegramClient telegramClient = new TelegramClient(telegramBot, properties);
            long startedAt = System.nanoTime();

            assertThatThrownBy(() -> telegramClient.sendMessage(1L, "hello")).isInstanceOf(RuntimeException.class);
            assertThat(Duration.ofNanos(System.nanoTime() - startedAt)).isLessThan(Duration.ofMillis(1_900));
        } finally {
            if (telegramBot != null) {
                telegramBot.shutdown();
            }
        }
    }

    @TestConfiguration
    @EnableConfigurationProperties(TelegramProperties.class)
    static class TestConfig {}
}
