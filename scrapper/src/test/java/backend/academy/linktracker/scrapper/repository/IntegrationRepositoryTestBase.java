package backend.academy.linktracker.scrapper.repository;

import java.nio.file.Files;
import java.nio.file.Path;
import javax.sql.DataSource;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.init.ScriptUtils;
import org.springframework.core.io.FileSystemResource;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

@Testcontainers
public abstract class IntegrationRepositoryTestBase {

    @Container
    static final PostgreSQLContainer<?> POSTGRES =
        new PostgreSQLContainer<>("postgres:17-alpine");

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
        registry.add("spring.task.scheduling.enabled", () -> "false");
    }

    @Autowired
    protected JdbcTemplate jdbcTemplate;

    @Autowired
    protected DataSource dataSource;

    @BeforeEach
    void cleanDatabase() {
        initializeSchemaIfNeeded();
        jdbcTemplate.execute("""
            truncate table subscription_tag, subscription, track_session, tag, link, telegram_chat
            restart identity cascade
            """);
    }

    private void initializeSchemaIfNeeded() {
        Boolean linkTableExists = jdbcTemplate.queryForObject(
                "select to_regclass('public.link') is not null",
                Boolean.class);

        if (Boolean.TRUE.equals(linkTableExists)) {
            return;
        }

        Path migrationPath = resolveMigrationPath();
        try (var connection = dataSource.getConnection()) {
            ScriptUtils.executeSqlScript(connection, new FileSystemResource(migrationPath));
        } catch (Exception exception) {
            throw new IllegalStateException("Failed to initialize database schema for integration tests", exception);
        }
    }

    private Path resolveMigrationPath() {
        Path[] candidates = {
            Path.of("..", "migrations", "001-init-schema.sql"),
            Path.of("migrations", "001-init-schema.sql")
        };

        for (Path candidate : candidates) {
            if (Files.exists(candidate)) {
                return candidate;
            }
        }

        throw new IllegalStateException("Migration file 001-init-schema.sql was not found");
    }
}
