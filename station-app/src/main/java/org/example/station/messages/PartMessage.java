package org.example.station.messages;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;

public record PartMessage(
        @NotBlank String animalRegistrationNumber,
        @NotBlank String partType,
        @Positive double weight,
        @NotBlank String trayNumber) {
}
