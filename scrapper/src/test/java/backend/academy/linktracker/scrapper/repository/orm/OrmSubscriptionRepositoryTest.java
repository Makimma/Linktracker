package backend.academy.linktracker.scrapper.repository.orm;

import backend.academy.linktracker.scrapper.repository.SubscriptionRepositoryTestBase;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = "app.database.access-type=orm")
public class OrmSubscriptionRepositoryTest extends SubscriptionRepositoryTestBase {
}
