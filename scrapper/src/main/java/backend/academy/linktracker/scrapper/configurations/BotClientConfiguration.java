package backend.academy.linktracker.scrapper.configurations;

import backend.academy.linktracker.scrapper.clients.bot.BotClient;
import backend.academy.linktracker.scrapper.clients.bot.BotGrpcClient;
import backend.academy.linktracker.scrapper.clients.bot.BotRestClient;
import backend.academy.linktracker.scrapper.properties.BotClientProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

@Configuration
public class BotClientConfiguration {

    @Bean
    @Primary
    public BotClient botClient(
            BotClientProperties properties,
            BotRestClient botRestClient,
            BotGrpcClient botGrpcClient) {
        return switch (properties.getTransport()) {
            case REST -> botRestClient;
            case GRPC -> botGrpcClient;
        };
    }
}
