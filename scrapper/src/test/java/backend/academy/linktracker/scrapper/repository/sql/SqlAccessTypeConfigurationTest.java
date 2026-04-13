package backend.academy.linktracker.scrapper.repository.sql;

import backend.academy.linktracker.scrapper.repository.AccessTypeConfigurationTestBase;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = "app.database.access-type=sql")
public class SqlAccessTypeConfigurationTest extends AccessTypeConfigurationTestBase {

    @Override
    protected Class<?> expectedLinkRepositoryClass() {
        return SqlLinkRepository.class;
    }

    @Override
    protected Class<?> expectedSubscriptionRepositoryClass() {
        return SqlSubscriptionRepository.class;
    }
}
