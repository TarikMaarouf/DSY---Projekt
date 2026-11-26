package org.example.station;

import org.example.station.messages.TrayMessage;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.springframework.amqp.AmqpConnectException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

import java.net.ConnectException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

// Ingen RabbitMQ: RabbitTemplate er en mock, så vi selv kan bestemme, hvornår "netværket" er nede
class StationPublisherTest {

    private final RabbitTemplate rabbitTemplate = mock(RabbitTemplate.class);
    private final StationPublisher publisher = new StationPublisher(rabbitTemplate);

    private void networkDown() {
        doThrow(new AmqpConnectException(new ConnectException("Connection refused")))
                .when(rabbitTemplate).convertAndSend(anyString(), anyString(), any(Object.class));
    }

    private void networkUp() {
        doNothing().when(rabbitTemplate).convertAndSend(anyString(), anyString(), any(Object.class));
    }

    @Test
    void messageIsSentWhenRabbitMqIsReachable() {
        TrayMessage tray = new TrayMessage("B-1", "skinke", 20.0);

        PublishResult result = publisher.publish("tray.created", tray);

        assertEquals("SENT", result.status());
        assertEquals(0, result.pendingInOutbox());
        verify(rabbitTemplate).convertAndSend("slaughterhouse", "tray.created", tray);
    }

    @Test
    void stationKeepsWorkingWhenNetworkIsDown() {
        networkDown();

        PublishResult first = publisher.publish("tray.created", new TrayMessage("B-1", "skinke", 20.0));
        PublishResult second = publisher.publish("tray.created", new TrayMessage("B-2", "ribben", 15.0));

        assertEquals("QUEUED_LOCALLY", first.status());
        assertEquals(2, second.pendingInOutbox());
    }

    @Test
    void outboxIsSentInOrderWhenNetworkIsBack() {
        TrayMessage first = new TrayMessage("B-1", "skinke", 20.0);
        TrayMessage second = new TrayMessage("B-2", "ribben", 15.0);
        networkDown();
        publisher.publish("tray.created", first);
        publisher.publish("tray.created", second);

        networkUp();
        assertTrue(publisher.flush());

        assertEquals(0, publisher.pending());
        InOrder order = inOrder(rabbitTemplate);
        order.verify(rabbitTemplate, atLeastOnce()).convertAndSend("slaughterhouse", "tray.created", first);
        order.verify(rabbitTemplate).convertAndSend("slaughterhouse", "tray.created", second);
    }
}
