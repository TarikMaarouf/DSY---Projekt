package org.example.messaging;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.amqp.core.*;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

// Part 4: stationerne sender deres registreringer til exchangen "slaughterhouse".
// Exchangen fordeler dem efter routing key til backendens køer, hvor de venter,
// indtil backend er klar (time uncoupling). Stationerne kender kun exchangen (space uncoupling).
//
//   station 1 --animal.registered--> |                | --> backend.animals
//   station 2 --tray.created-------> | slaughterhouse | --> backend.trays
//   station 2 --part.registered----> |    (topic)     | --> backend.parts
//   station 3 --product.packed-----> |                | --> backend.products
//
// Beskeder, der ikke kan behandles, ender i backend.rejected i stedet for at gå tabt.
@Configuration
public class RabbitConfig {

    public static final String EXCHANGE = "slaughterhouse";
    public static final String REJECTED_EXCHANGE = "slaughterhouse.rejected";

    public static final String ANIMAL_QUEUE = "backend.animals";
    public static final String TRAY_QUEUE = "backend.trays";
    public static final String PART_QUEUE = "backend.parts";
    public static final String PRODUCT_QUEUE = "backend.products";
    public static final String REJECTED_QUEUE = "backend.rejected";

    @Bean
    public TopicExchange slaughterhouseExchange() {
        return new TopicExchange(EXCHANGE);
    }

    @Bean
    public Queue animalQueue() {
        return registrationQueue(ANIMAL_QUEUE);
    }

    @Bean
    public Queue trayQueue() {
        return registrationQueue(TRAY_QUEUE);
    }

    @Bean
    public Queue partQueue() {
        return registrationQueue(PART_QUEUE);
    }

    @Bean
    public Queue productQueue() {
        return registrationQueue(PRODUCT_QUEUE);
    }

    @Bean
    public Binding animalBinding() {
        return BindingBuilder.bind(animalQueue()).to(slaughterhouseExchange()).with("animal.registered");
    }

    @Bean
    public Binding trayBinding() {
        return BindingBuilder.bind(trayQueue()).to(slaughterhouseExchange()).with("tray.created");
    }

    @Bean
    public Binding partBinding() {
        return BindingBuilder.bind(partQueue()).to(slaughterhouseExchange()).with("part.registered");
    }

    @Bean
    public Binding productBinding() {
        return BindingBuilder.bind(productQueue()).to(slaughterhouseExchange()).with("product.packed");
    }

    // Dead letter: afviste beskeder
    @Bean
    public FanoutExchange rejectedExchange() {
        return new FanoutExchange(REJECTED_EXCHANGE);
    }

    @Bean
    public Queue rejectedQueue() {
        return QueueBuilder.durable(REJECTED_QUEUE).build();
    }

    @Bean
    public Binding rejectedBinding() {
        return BindingBuilder.bind(rejectedQueue()).to(rejectedExchange());
    }

    // Beskederne er JSON. Springs egen ObjectMapper bruges, så datoer som "2026-11-20" kan læses.
    @Bean
    public MessageConverter messageConverter(ObjectMapper objectMapper) {
        return new Jackson2JsonMessageConverter(objectMapper);
    }

    // Durable: køen overlever, at RabbitMQ genstarter
    private Queue registrationQueue(String name) {
        return QueueBuilder.durable(name).deadLetterExchange(REJECTED_EXCHANGE).build();
    }
}
