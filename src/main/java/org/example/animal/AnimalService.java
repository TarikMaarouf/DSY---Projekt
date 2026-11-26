package org.example.animal;

import jakarta.validation.Valid;
import org.example.common.ConflictException;
import org.springframework.stereotype.Service;
import org.springframework.validation.annotation.Validated;

import java.time.LocalDate;
import java.util.List;

// Station 1: forretningsreglerne for registrering af dyr.
// Bruges både af REST-controlleren (Part 3) og af RabbitMQ-listeneren (Part 4).
@Service
@Validated
public class AnimalService {

    private final AnimalRepository repository;

    public AnimalService(AnimalRepository repository) {
        this.repository = repository;
    }

    public Animal register(@Valid Animal animal) {
        if (repository.existsById(animal.getRegistrationNumber())) {
            throw new ConflictException("Animal already registered: " + animal.getRegistrationNumber());
        }
        return repository.save(animal);
    }

    public boolean exists(String registrationNumber) {
        return repository.existsById(registrationNumber);
    }

    public Animal get(String registrationNumber) {
        return repository.findById(registrationNumber)
                .orElseThrow(() -> new AnimalNotFoundException(registrationNumber));
    }

    public List<Animal> findByArrivalDate(LocalDate date) {
        return repository.findByArrivalDate(date);
    }

    public List<Animal> findByOrigin(String origin) {
        return repository.findByOrigin(origin);
    }

    public List<Animal> findAll() {
        return repository.findAll();
    }
}
