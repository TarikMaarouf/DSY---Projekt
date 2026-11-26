package org.example.station;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

// Viser, hvor mange registreringer der venter på at blive sendt
@RestController
public class OutboxController {

    private final StationPublisher publisher;

    public OutboxController(StationPublisher publisher) {
        this.publisher = publisher;
    }

    @GetMapping("/outbox")
    public PublishResult outbox() {
        int pending = publisher.pending();
        return new PublishResult(pending == 0 ? "SENT" : "QUEUED_LOCALLY", pending);
    }
}
