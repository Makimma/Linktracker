package backend.academy.linktracker.scrapper.repository;

import java.nio.file.Files;
import java.nio.file.Path;
import javax.sql.DataSource;
import liquibase.Contexts;
import liquibase.LabelExpression;
import liquibase.Liquibase;
import liquibase.database.DatabaseFactory;
import liquibase.database.jvm.JdbcConnection;
import liquibase.resource.DirectoryResourceAccessor;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;

public abstract class IntegrationRepositoryTestBase {

    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:18-alpine");

    static {
        POSTGRES.start();
    }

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
            truncate table outbox_message, subscription_tag, subscription, track_session, tag, link, telegram_chat
            restart identity cascade
            """);
    }

    private void initializeSchemaIfNeeded() {
        Boolean linkTableExists = jdbcTemplate.queryForObject(
                "select to_regclass('public.link') is not null and to_regclass('public.outbox_message') is not null",
                Boolean.class);

        if (Boolean.TRUE.equals(linkTableExists)) {
            return;
        }

        Path masterMigrationPath = resolveMasterMigrationPath();
        try (var connection = dataSource.getConnection()) {
            var database =
                    DatabaseFactory.getInstance().findCorrectDatabaseImplementation(new JdbcConnection(connection));
            try (var liquibase = new Liquibase(
                    masterMigrationPath.getFileName().toString(),
                    new DirectoryResourceAccessor(masterMigrationPath.getParent()),
                    database)) {
                liquibase.update(new Contexts(), new LabelExpression());
            }
        } catch (Exception exception) {
            throw new IllegalStateException("Failed to initialize database schema for integration tests", exception);
        }
    }

    private Path resolveMasterMigrationPath() {
        Path[] candidates = {Path.of("..", "migrations", "master.xml"), Path.of("migrations", "master.xml")};

        for (Path candidate : candidates) {
            if (Files.exists(candidate)) {
                return candidate;
            }
        }

        throw new IllegalStateException("Migration file master.xml was not found");
    }
}
