package backend.academy.linktracker.scrapper.configurations;

import backend.academy.linktracker.grpc.bot.BotServiceGrpc;
import backend.academy.linktracker.scrapper.properties.BotGrpcProperties;
import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class BotGrpcConfiguration {

    @Bean(destroyMethod = "shutdownNow")
    public ManagedChannel botManagedChannel(BotGrpcProperties properties) {
        return ManagedChannelBuilder
            .forAddress(properties.getHost(), properties.getPort())
            .usePlaintext()
            .build();
    }

    @Bean
    public BotServiceGrpc.BotServiceBlockingStub botServiceBlockingStub(ManagedChannel botManagedChannel) {
        return BotServiceGrpc.newBlockingStub(botManagedChannel);
    }
}
