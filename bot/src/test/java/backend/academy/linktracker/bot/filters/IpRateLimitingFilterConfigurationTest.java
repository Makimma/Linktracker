package backend.academy.linktracker.bot.filters;

import static org.assertj.core.api.Assertions.assertThat;

import backend.academy.linktracker.bot.properties.RateLimitingProperties;
import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;

class IpRateLimitingFilterConfigurationTest {

    private final ApplicationContextRunner contextRunner =
            new ApplicationContextRunner().withUserConfiguration(TestConfiguration.class);

    @Test
    void context_whenRateLimitingIsEnabled_thenCreatesFilter() {
        contextRunner.withPropertyValues("app.rate-limiting.enabled=true").run(context -> assertThat(context)
                .hasSingleBean(IpRateLimitingFilter.class));
    }

    @Test
    void context_whenExcludedPathsConfigured_thenBindsProperties() {
        contextRunner
                .withPropertyValues(
                        "app.rate-limiting.enabled=true", "app.rate-limiting.excluded-paths[0]=/actuator/**")
                .run(context -> assertThat(
                                context.getBean(RateLimitingProperties.class).getExcludedPaths())
                        .containsExactly("/actuator/**"));
    }

    @Test
    void context_whenRateLimitingIsDisabled_thenDoesNotCreateFilter() {
        contextRunner.withPropertyValues("app.rate-limiting.enabled=false").run(context -> assertThat(context)
                .doesNotHaveBean(IpRateLimitingFilter.class));
    }

    @Configuration
    @Import(IpRateLimitingFilter.class)
    @EnableConfigurationProperties(RateLimitingProperties.class)
    static class TestConfiguration {}
}
