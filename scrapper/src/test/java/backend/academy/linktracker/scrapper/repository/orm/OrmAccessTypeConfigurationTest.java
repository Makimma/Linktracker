package backend.academy.linktracker.scrapper.repository.orm;

import backend.academy.linktracker.scrapper.repository.AccessTypeConfigurationTestBase;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = "app.database.access-type=orm")
public class OrmAccessTypeConfigurationTest extends AccessTypeConfigurationTestBase {

    @Override
    protected Class<?> expectedLinkRepositoryClass() {
        return OrmLinkRepository.class;
    }

    @Override
    protected Class<?> expectedSubscriptionRepositoryClass() {
        return OrmSubscriptionRepository.class;
    }
}
