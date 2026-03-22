package backend.academy.linktracker.scrapper.repository;

import org.junit.jupiter.api.Test;
import org.springframework.aop.support.AopUtils;
import org.springframework.beans.factory.annotation.Autowired;

import static org.assertj.core.api.Assertions.assertThat;

public abstract class AccessTypeConfigurationTestBase extends IntegrationRepositoryTestBase {

    @Autowired
    protected LinkRepository linkRepository;

    @Autowired
    protected SubscriptionRepository subscriptionRepository;

    @Test
    void context_whenAccessTypeIsConfigured_thenUseExpectedLinkRepositoryImplementation() {
        assertThat(AopUtils.getTargetClass(linkRepository)).isEqualTo(expectedLinkRepositoryClass());
    }

    @Test
    void context_whenAccessTypeIsConfigured_thenUseExpectedSubscriptionRepositoryImplementation() {
        assertThat(AopUtils.getTargetClass(subscriptionRepository)).isEqualTo(expectedSubscriptionRepositoryClass());
    }

    protected abstract Class<?> expectedLinkRepositoryClass();

    protected abstract Class<?> expectedSubscriptionRepositoryClass();
}
