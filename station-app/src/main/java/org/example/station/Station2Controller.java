package org.example.station;

import jakarta.validation.Valid;
import org.example.station.messages.PartMessage;
import org.example.station.messages.TrayMessage;
import org.springframework.context.annotation.Profile;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

// Station 2: dyr skæres i dele, og delene lægges i bakker
@RestController
@Profile("station2")
public class Station2Controller {

    private final StationPublisher publisher;

    public Station2Controller(StationPublisher publisher) {
        this.publisher = publisher;
    }

    @PostMapping("/trays")
    public ResponseEntity<PublishResult> createTray(@Valid @RequestBody TrayMessage tray) {
        return ResponseEntity.accepted().body(publisher.publish(StationRabbitConfig.TRAY_CREATED, tray));
    }

    @PostMapping("/parts")
    public ResponseEntity<PublishResult> registerPart(@Valid @RequestBody PartMessage part) {
        return ResponseEntity.accepted().body(publisher.publish(StationRabbitConfig.PART_REGISTERED, part));
    }
}
