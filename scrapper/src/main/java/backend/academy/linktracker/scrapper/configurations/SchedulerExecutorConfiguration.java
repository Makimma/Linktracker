package backend.academy.linktracker.scrapper.configurations;

import backend.academy.linktracker.scrapper.properties.SchedulerProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Configuration
public class SchedulerExecutorConfiguration {
    @Bean(destroyMethod = "shutdown")
    public ExecutorService executorService(SchedulerProperties schedulerProperties) {
        return Executors.newFixedThreadPool(schedulerProperties.getParallelism());
    }
}
