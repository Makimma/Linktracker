package backend.academy.linktracker.scrapper.repository.sql;

import backend.academy.linktracker.scrapper.repository.TelegramChatRepositoryTestBase;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = "app.database.access-type=sql")
public class SqlTelegramChatRepositoryTest extends TelegramChatRepositoryTestBase {
}
