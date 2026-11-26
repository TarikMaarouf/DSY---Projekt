package org.example.animal;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/animals")
@Tag(name = "Station 1: Animals", description = "Registrering af dyr ved station 1")
public class AnimalController {

    private final AnimalService service;

    public AnimalController(AnimalService service) {
        this.service = service;
    }

    @PostMapping
    @Operation(summary = "Registrer et nyt dyr")
    public ResponseEntity<Animal> createAnimal(@Valid @RequestBody Animal animal) {
        Animal saved = service.register(animal);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{registrationNumber}")
                .buildAndExpand(saved.getRegistrationNumber())
                .toUri();
        return ResponseEntity.created(location).body(saved);
    }

    @GetMapping("/{registrationNumber}")
    @Operation(summary = "Hent ét dyr ud fra registreringsnummer")
    public Animal getAnimal(@PathVariable String registrationNumber) {
        return service.get(registrationNumber);
    }

    @GetMapping
    @Operation(summary = "Hent dyr, evt. filtreret på ankomstdato eller oprindelse")
    public List<Animal> getAnimals(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) String origin) {
        if (date != null) {
            return service.findByArrivalDate(date);
        }
        if (origin != null) {
            return service.findByOrigin(origin);
        }
        return service.findAll();
    }
}
