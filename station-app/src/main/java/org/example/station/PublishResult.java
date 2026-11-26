package org.example.station;

// Svaret til den, der bruger stationen.
// SENT: beskeden er afleveret til RabbitMQ. QUEUED_LOCALLY: RabbitMQ kunne ikke nås,
// så beskeden ligger i stationens outbox og bliver sendt, når forbindelsen er tilbage.
public record PublishResult(String status, int pendingInOutbox) {
}
