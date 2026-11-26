package org.example.station;

import jakarta.validation.Valid;
import org.example.station.messages.AnimalMessage;
import org.springframework.context.annotation.Profile;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

// Station 1: dyr ankommer, vejes og registreres.
// 202 Accepted: stationen har taget imod registreringen, men backend har ikke gemt den endnu (asynkront).
@RestController
@Profile("station1")
public class Station1Controller {

    private final StationPublisher publisher;

    public Station1Controller(StationPublisher publisher) {
        this.publisher = publisher;
    }

    @PostMapping("/animals")
    public ResponseEntity<PublishResult> registerAnimal(@Valid @RequestBody AnimalMessage animal) {
        return ResponseEntity.accepted().body(publisher.publish(StationRabbitConfig.ANIMAL_REGISTERED, animal));
    }
}
