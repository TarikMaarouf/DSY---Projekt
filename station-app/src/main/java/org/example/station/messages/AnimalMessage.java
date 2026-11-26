package org.example.station.messages;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.time.LocalDate;

// Beskederne har samme feltnavne som backendens klasser. JSON er aftalen mellem dem,
// så de to programmer deler ingen kode.
public record AnimalMessage(
        @NotBlank String registrationNumber,
        @NotNull LocalDate arrivalDate,
        @Positive double weight,
        @NotBlank String origin) {
}
