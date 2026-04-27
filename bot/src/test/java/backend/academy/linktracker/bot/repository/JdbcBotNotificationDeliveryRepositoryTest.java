package backend.academy.linktracker.bot.repository;

import static org.assertj.core.api.Assertions.assertThat;

import backend.academy.linktracker.bot.entities.BotNotificationDeliveryStatus;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import javax.sql.DataSource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.FileSystemResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.jdbc.datasource.init.ScriptUtils;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

@Testcontainers
class JdbcBotNotificationDeliveryRepositoryTest {

    private static final UUID EVENT_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final Instant NOW = Instant.parse("2026-03-10T12:00:00Z");

    @Container
    static final PostgreSQLContainer POSTGRES =
            new PostgreSQLContainer(DockerImageName.parse("postgres:18-alpine"));

    private DataSource dataSource;
    private JdbcTemplate jdbcTemplate;
    private JdbcBotNotificationDeliveryRepository repository;

    @BeforeEach
    void setUp() throws Exception {
        dataSource = dataSource();
        jdbcTemplate = new JdbcTemplate(dataSource);
        repository = new JdbcBotNotificationDeliveryRepository(new NamedParameterJdbcTemplate(dataSource));

        jdbcTemplate.execute("drop table if exists bot_notification_delivery");
        try (var connection = dataSource.getConnection()) {
            ScriptUtils.executeSqlScript(
                    connection,
                    new FileSystemResource(migrationPath()));
        }
    }

    @Test
    void createPendingDeliveries_whenCalledTwice_thenKeepsSingleDeliveryPerChat() {
        repository.createPendingDeliveries(EVENT_ID, List.of(10L, 20L), NOW);
        repository.createPendingDeliveries(EVENT_ID, List.of(10L, 20L), NOW);

        Integer count = jdbcTemplate.queryForObject("select count(*) from bot_notification_delivery", Integer.class);

        assertThat(count).isEqualTo(2);
    }

    @Test
    void claimDeliveries_whenDeliveryIsAlreadySent_thenDoesNotClaimItAgain() {
        repository.createPendingDeliveries(EVENT_ID, List.of(10L, 20L), NOW);
        repository.markSent(EVENT_ID, 10L, NOW.plusSeconds(1));

        var deliveries =
                repository.claimDeliveries(EVENT_ID, List.of(10L, 20L), NOW.plusSeconds(2), NOW.plusSeconds(62));

        assertThat(deliveries).singleElement().satisfies(delivery -> {
            assertThat(delivery.getChatId()).isEqualTo(20L);
            assertThat(delivery.getStatus()).isEqualTo(BotNotificationDeliveryStatus.PROCESSING);
            assertThat(delivery.getAttempts()).isEqualTo(1);
        });
    }

    @Test
    void claimDeliveries_whenDeliveryFailed_thenClaimsItAgain() {
        repository.createPendingDeliveries(EVENT_ID, List.of(10L), NOW);
        repository.claimDeliveries(EVENT_ID, List.of(10L), NOW, NOW.plusSeconds(60));
        repository.markFailed(EVENT_ID, 10L, "telegram is unavailable", NOW.plusSeconds(1));

        var deliveries =
                repository.claimDeliveries(EVENT_ID, List.of(10L), NOW.plusSeconds(2), NOW.plusSeconds(62));

        assertThat(deliveries).singleElement().satisfies(delivery -> {
            assertThat(delivery.getChatId()).isEqualTo(10L);
            assertThat(delivery.getStatus()).isEqualTo(BotNotificationDeliveryStatus.PROCESSING);
            assertThat(delivery.getAttempts()).isEqualTo(2);
            assertThat(delivery.getLastError()).isNull();
        });
    }

    @Test
    void claimDeliveries_whenProcessingLockIsStillActive_thenDoesNotClaimIt() {
        repository.createPendingDeliveries(EVENT_ID, List.of(10L), NOW);
        repository.claimDeliveries(EVENT_ID, List.of(10L), NOW, NOW.plusSeconds(60));

        var deliveries =
                repository.claimDeliveries(EVENT_ID, List.of(10L), NOW.plusSeconds(30), NOW.plusSeconds(90));

        assertThat(deliveries).isEmpty();
    }

    @Test
    void claimDeliveries_whenProcessingLockExpired_thenClaimsItAgain() {
        repository.createPendingDeliveries(EVENT_ID, List.of(10L), NOW);
        repository.claimDeliveries(EVENT_ID, List.of(10L), NOW, NOW.plusSeconds(60));

        var deliveries =
                repository.claimDeliveries(EVENT_ID, List.of(10L), NOW.plusSeconds(61), NOW.plusSeconds(121));

        assertThat(deliveries).singleElement().satisfies(delivery -> {
            assertThat(delivery.getChatId()).isEqualTo(10L);
            assertThat(delivery.getStatus()).isEqualTo(BotNotificationDeliveryStatus.PROCESSING);
            assertThat(delivery.getAttempts()).isEqualTo(2);
        });
    }

    private static DataSource dataSource() {
        DriverManagerDataSource dataSource = new DriverManagerDataSource();
        dataSource.setUrl(POSTGRES.getJdbcUrl());
        dataSource.setUsername(POSTGRES.getUsername());
        dataSource.setPassword(POSTGRES.getPassword());
        return dataSource;
    }

    private static Path migrationPath() {
        Path[] candidates = {
            Path.of("..", "bot-migrations", "001-bot-notification-delivery.sql"),
            Path.of("bot-migrations", "001-bot-notification-delivery.sql")
        };

        for (Path candidate : candidates) {
            if (Files.exists(candidate)) {
                return candidate;
            }
        }

        throw new IllegalStateException("bot notification delivery migration was not found");
    }
}
