package org.example.station;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.ArrayDeque;
import java.util.Deque;

// "Work shouldn't stop at a station just because the network is down."
// Stationen sender sine registreringer til RabbitMQ. Kan RabbitMQ ikke nås, lægges beskeden i en
// lokal outbox, og stationen arbejder videre. Hvert 5. sekund prøves outboxen igen, i samme rækkefølge.
@Component
public class StationPublisher {

    private static final Logger log = LoggerFactory.getLogger(StationPublisher.class);

    private final RabbitTemplate rabbitTemplate;
    private final Deque<OutgoingMessage> outbox = new ArrayDeque<>();

    record OutgoingMessage(String routingKey, Object payload) {
    }

    public StationPublisher(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public synchronized PublishResult publish(String routingKey, Object payload) {
        // Nye beskeder stilles altid bagerst, så rækkefølgen bevares
        outbox.addLast(new OutgoingMessage(routingKey, payload));
        boolean allSent = flush();
        return new PublishResult(allSent ? "SENT" : "QUEUED_LOCALLY", outbox.size());
    }

    @Scheduled(fixedDelayString = "${station.retry-interval-ms:5000}")
    public synchronized boolean flush() {
        while (!outbox.isEmpty()) {
            OutgoingMessage next = outbox.peekFirst();
            try {
                rabbitTemplate.convertAndSend(StationRabbitConfig.EXCHANGE, next.routingKey(), next.payload());
                outbox.removeFirst();
                log.info("Sent {}", next.routingKey());
            } catch (AmqpException e) {
                log.warn("RabbitMQ unreachable, {} message(s) waiting in the outbox: {}", outbox.size(), e.getMessage());
                return false;
            }
        }
        return true;
    }

    public synchronized int pending() {
        return outbox.size();
    }
}
