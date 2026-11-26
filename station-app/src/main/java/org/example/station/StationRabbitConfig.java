package org.example.station;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

// Stationen kender kun exchangen og routing keys. Den ved ikke, hvilke køer eller
// services der modtager beskederne (space uncoupling).
@Configuration
public class StationRabbitConfig {

    public static final String EXCHANGE = "slaughterhouse";

    public static final String ANIMAL_REGISTERED = "animal.registered";
    public static final String TRAY_CREATED = "tray.created";
    public static final String PART_REGISTERED = "part.registered";
    public static final String PRODUCT_PACKED = "product.packed";

    // Samme exchange som backend erklærer. Det er ufarligt at erklære den begge steder.
    @Bean
    public TopicExchange slaughterhouseExchange() {
        return new TopicExchange(EXCHANGE);
    }

    @Bean
    public MessageConverter messageConverter(ObjectMapper objectMapper) {
        return new Jackson2JsonMessageConverter(objectMapper);
    }
}
