package backend.academy.linktracker.scrapper.repository.sql;

import backend.academy.linktracker.scrapper.repository.OutboxMessageRepositoryTestBase;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = "app.database.access-type=sql")
public class SqlOutboxMessageRepositoryTest extends OutboxMessageRepositoryTestBase {}
