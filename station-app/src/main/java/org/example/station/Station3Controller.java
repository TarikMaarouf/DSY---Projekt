package org.example.station;

import jakarta.validation.Valid;
import org.example.station.messages.ProductMessage;
import org.springframework.context.annotation.Profile;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

// Station 3: produkter pakkes ud fra bakkerne
@RestController
@Profile("station3")
public class Station3Controller {

    private final StationPublisher publisher;

    public Station3Controller(StationPublisher publisher) {
        this.publisher = publisher;
    }

    @PostMapping("/products")
    public ResponseEntity<PublishResult> packProduct(@Valid @RequestBody ProductMessage product) {
        return ResponseEntity.accepted().body(publisher.publish(StationRabbitConfig.PRODUCT_PACKED, product));
    }
}
