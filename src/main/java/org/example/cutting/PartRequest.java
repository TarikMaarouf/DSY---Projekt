package org.example.cutting;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;

// Station 2 har skåret en del af et dyr og lagt den i en bakke
public record PartRequest(
        @NotBlank String animalRegistrationNumber,
        @NotBlank String partType,
        @Positive double weight,
        @NotBlank String trayNumber) {
}
