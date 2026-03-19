package backend.academy.linktracker.scrapper.configurations;

import backend.academy.linktracker.scrapper.clients.bot.BotClient;
import backend.academy.linktracker.scrapper.clients.bot.BotGrpcClient;
import backend.academy.linktracker.scrapper.clients.bot.BotRestClient;
import backend.academy.linktracker.scrapper.properties.BotClientProperties;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

@Slf4j
@Configuration
public class BotClientConfiguration {

    @Bean
    @Primary
    public BotClient botClient(
            BotClientProperties properties, BotRestClient botRestClient, BotGrpcClient botGrpcClient) {
        BotClient client =
                switch (properties.getTransport()) {
                    case REST -> botRestClient;
                    case GRPC -> botGrpcClient;
                };

        log.atInfo()
                .addKeyValue("transport", properties.getTransport())
                .addKeyValue("clientClass", client.getClass().getSimpleName())
                .log("Selected bot client transport");

        return client;
    }
}
