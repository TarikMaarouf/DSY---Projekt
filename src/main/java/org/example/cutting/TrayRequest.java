package org.example.cutting;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;

// Station 2 tager en ny bakke i brug. Samme form i REST-body (Part 3.5) og RabbitMQ-besked (Part 4).
public record TrayRequest(
        @NotBlank String trayNumber,
        @NotBlank String partType,
        @Positive double maxWeight) {
}
