package backend.academy.linktracker.bot.configuration;

import backend.academy.linktracker.bot.clients.scrapper.ScrapperClient;
import backend.academy.linktracker.bot.clients.scrapper.ScrapperGrpcClient;
import backend.academy.linktracker.bot.clients.scrapper.ScrapperRestClient;
import backend.academy.linktracker.bot.properties.ScrapperClientProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

@Configuration
public class ScrapperClientConfiguration {
    @Bean
    @Primary
    public ScrapperClient scrapperClient(
            ScrapperClientProperties properties,
            ScrapperRestClient scrapperRestClient,
            ScrapperGrpcClient scrapperGrpcClient) {
        return switch (properties.getTransport()) {
            case REST -> scrapperRestClient;
            case GRPC -> scrapperGrpcClient;
        };
    }
}
