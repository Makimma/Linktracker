package backend.academy.linktracker.ai.configuration;

import com.example.notification.ProcessedLinkUpdateEvent;
import com.example.notification.RawLinkUpdateEvent;
import io.confluent.kafka.serializers.KafkaAvroSerializer;
import java.util.LinkedHashMap;
import org.apache.kafka.common.serialization.ByteArraySerializer;
import org.apache.kafka.common.serialization.Serializer;
import org.apache.kafka.common.serialization.StringSerializer;
import org.springframework.boot.kafka.autoconfigure.KafkaProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.core.ProducerFactory;
import org.springframework.kafka.support.serializer.DelegatingByTypeSerializer;

@Configuration
public class KafkaProducerConfiguration {

    @Bean
    public ProducerFactory<String, Object> kafkaProducerFactory(KafkaProperties kafkaProperties) {
        var producerProperties = kafkaProperties.buildProducerProperties();
        var serializers = new LinkedHashMap<Class<?>, Serializer<?>>();
        serializers.put(byte[].class, new ByteArraySerializer());
        serializers.put(RawLinkUpdateEvent.class, new KafkaAvroSerializer());
        serializers.put(ProcessedLinkUpdateEvent.class, new KafkaAvroSerializer());

        return new DefaultKafkaProducerFactory<>(
                producerProperties, new StringSerializer(), new DelegatingByTypeSerializer(serializers));
    }

    @Bean
    public KafkaTemplate<String, Object> kafkaTemplate(ProducerFactory<String, Object> kafkaProducerFactory) {
        return new KafkaTemplate<>(kafkaProducerFactory);
    }
}
