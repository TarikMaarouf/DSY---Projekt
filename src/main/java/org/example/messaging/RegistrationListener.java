package org.example.messaging;

import org.example.animal.Animal;
import org.example.animal.AnimalService;
import org.example.cutting.CuttingService;
import org.example.cutting.PartRequest;
import org.example.cutting.TrayRequest;
import org.example.packing.PackingService;
import org.example.packing.ProductRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

// Part 4: backend henter stationernes beskeder fra køerne og gemmer dem med de samme
// services, som REST-controllerne bruger. Kaster en metode en exception, prøver Spring igen
// (se retry i application.properties). Lykkes det stadig ikke, havner beskeden i backend.rejected.
@Component
public class RegistrationListener {

    private static final Logger log = LoggerFactory.getLogger(RegistrationListener.class);

    private final AnimalService animalService;
    private final CuttingService cuttingService;
    private final PackingService packingService;

    public RegistrationListener(AnimalService animalService, CuttingService cuttingService,
                                PackingService packingService) {
        this.animalService = animalService;
        this.cuttingService = cuttingService;
        this.packingService = packingService;
    }

    @RabbitListener(queues = RabbitConfig.ANIMAL_QUEUE)
    public void onAnimalRegistered(Animal animal) {
        // RabbitMQ leverer mindst én gang. Kommer samme dyr igen, ignoreres det (idempotent modtager).
        if (animalService.exists(animal.getRegistrationNumber())) {
            log.info("Animal {} is already registered, message ignored", animal.getRegistrationNumber());
            return;
        }
        animalService.register(animal);
        log.info("Station 1: animal {} registered", animal.getRegistrationNumber());
    }

    @RabbitListener(queues = RabbitConfig.TRAY_QUEUE)
    public void onTrayCreated(TrayRequest tray) {
        if (cuttingService.trayExists(tray.trayNumber())) {
            log.info("Tray {} already exists, message ignored", tray.trayNumber());
            return;
        }
        cuttingService.createTray(tray);
        log.info("Station 2: tray {} created for {}", tray.trayNumber(), tray.partType());
    }

    @RabbitListener(queues = RabbitConfig.PART_QUEUE)
    public void onPartRegistered(PartRequest part) {
        cuttingService.registerPart(part);
        log.info("Station 2: {} from animal {} put in tray {}",
                part.partType(), part.animalRegistrationNumber(), part.trayNumber());
    }

    @RabbitListener(queues = RabbitConfig.PRODUCT_QUEUE)
    public void onProductPacked(ProductRequest product) {
        var saved = packingService.registerProduct(product);
        log.info("Station 3: product {} ({}) packed from trays {}", saved.id(), saved.productType(), saved.trayNumbers());
    }
}
