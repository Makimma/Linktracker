package backend.academy.linktracker.ai.properties;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.boot.validation.autoconfigure.ValidationAutoConfiguration;
import org.springframework.context.annotation.Configuration;

class AiAgentPropertiesValidationTest {

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(ValidationAutoConfiguration.class))
            .withUserConfiguration(PropertiesConfiguration.class)
            .withPropertyValues(
                    "ai-agent.summarization.api-key=test-api-key", "ai-agent.summarization.folder-id=test-folder");

    @Test
    void context_whenStopWordIsBlank_thenFailsToStart() {
        contextRunner.withPropertyValues("ai-agent.filtering.stop-words[0]= ").run(context -> assertThat(context)
                .hasFailed());
    }

    @Test
    void context_whenExcludedAuthorIsBlank_thenFailsToStart() {
        contextRunner
                .withPropertyValues("ai-agent.filtering.excluded-authors[0]= ")
                .run(context -> assertThat(context).hasFailed());
    }

    @Test
    void context_whenHighPriorityKeywordIsBlank_thenFailsToStart() {
        contextRunner
                .withPropertyValues("ai-agent.prioritization.high-keywords[0]= ")
                .run(context -> assertThat(context).hasFailed());
    }

    @Test
    void context_whenLowPriorityKeywordIsBlank_thenFailsToStart() {
        contextRunner
                .withPropertyValues("ai-agent.prioritization.low-keywords[0]= ")
                .run(context -> assertThat(context).hasFailed());
    }

    @Test
    void context_whenGroupingWindowIsZero_thenFailsToStart() {
        contextRunner
                .withPropertyValues("ai-agent.grouping.window-ms=0")
                .run(context -> assertThat(context).hasFailed());
    }

    @Test
    void context_whenGroupingWindowIsNegative_thenFailsToStart() {
        contextRunner
                .withPropertyValues("ai-agent.grouping.window-ms=-1")
                .run(context -> assertThat(context).hasFailed());
    }

    @Test
    void context_whenPrioritizationAndGroupingPropertiesAreValid_thenBindsProperties() {
        contextRunner
                .withPropertyValues(
                        "ai-agent.prioritization.high-keywords[0]=critical",
                        "ai-agent.prioritization.high-keywords[1]=security",
                        "ai-agent.prioritization.low-keywords[0]=docs",
                        "ai-agent.grouping.window-ms=15000")
                .run(context -> {
                    assertThat(context).hasNotFailed();

                    AiAgentProperties properties = context.getBean(AiAgentProperties.class);
                    assertThat(properties.getPrioritization().getHighKeywords())
                            .containsExactly("critical", "security");
                    assertThat(properties.getPrioritization().getLowKeywords())
                            .containsExactly("docs");
                    assertThat(properties.getGrouping().getWindowMs()).isEqualTo(15000);
                });
    }

    @Configuration(proxyBeanMethods = false)
    @EnableConfigurationProperties(AiAgentProperties.class)
    static class PropertiesConfiguration {}
}
