package backend.academy.linktracker.scrapper.configurations;

import backend.academy.linktracker.scrapper.properties.SchedulerProperties;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class SchedulerExecutorConfiguration {
    @Bean(destroyMethod = "shutdown")
    public ExecutorService executorService(SchedulerProperties schedulerProperties) {
        return Executors.newFixedThreadPool(schedulerProperties.getThreadCount());
    }
}
