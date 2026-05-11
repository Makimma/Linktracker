package backend.academy.linktracker.scrapper.services.updates;

import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = "app.database.access-type=orm")
class OrmLinkUpdateOutboxServiceTransactionTest extends LinkUpdateOutboxServiceTransactionTestBase {}
