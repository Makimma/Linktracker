package backend.academy.linktracker.bot.configuration;

import backend.academy.linktracker.bot.properties.ScrapperGrpcProperties;
import backend.academy.linktracker.grpc.scrapper.ScrapperServiceGrpc;
import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ScrapperGrpcConfiguration {

    @Bean(destroyMethod = "shutdownNow")
    public ManagedChannel scrapperManagedChannel(ScrapperGrpcProperties properties) {
        return ManagedChannelBuilder
            .forAddress(properties.getHost(), properties.getPort())
            .usePlaintext()
            .build();
    }

    @Bean
    public ScrapperServiceGrpc.ScrapperServiceBlockingStub scrapperServiceBlockingStub(
        ManagedChannel scrapperManagedChannel
    ) {
        return ScrapperServiceGrpc.newBlockingStub(scrapperManagedChannel);
    }
}
