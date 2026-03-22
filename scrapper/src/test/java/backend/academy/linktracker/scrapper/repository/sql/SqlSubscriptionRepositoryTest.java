package backend.academy.linktracker.scrapper.repository.sql;

import backend.academy.linktracker.scrapper.repository.SubscriptionRepositoryTestBase;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = "app.database.access-type=sql")
public class SqlSubscriptionRepositoryTest extends SubscriptionRepositoryTestBase {
}
