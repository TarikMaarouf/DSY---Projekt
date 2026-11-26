package org.example.station.messages;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;

public record TrayMessage(
        @NotBlank String trayNumber,
        @NotBlank String partType,
        @Positive double maxWeight) {
}
