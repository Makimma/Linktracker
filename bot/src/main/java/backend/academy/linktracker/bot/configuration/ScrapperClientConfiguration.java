package backend.academy.linktracker.bot.configuration;

import backend.academy.linktracker.bot.clients.scrapper.ScrapperClient;
import backend.academy.linktracker.bot.clients.scrapper.ScrapperGrpcClient;
import backend.academy.linktracker.bot.clients.scrapper.ScrapperRestClient;
import backend.academy.linktracker.bot.properties.ScrapperClientProperties;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

@Slf4j
@Configuration
public class ScrapperClientConfiguration {
    @Bean
    @Primary
    public ScrapperClient scrapperClient(
            ScrapperClientProperties properties,
            ScrapperRestClient scrapperRestClient,
            ScrapperGrpcClient scrapperGrpcClient) {
        ScrapperClient client =
                switch (properties.getTransport()) {
                    case REST -> scrapperRestClient;
                    case GRPC -> scrapperGrpcClient;
                };

        log.atInfo()
                .addKeyValue("transport", properties.getTransport())
                .addKeyValue("clientClass", client.getClass().getSimpleName())
                .log("Selected scrapper client transport");

        return client;
    }
}
