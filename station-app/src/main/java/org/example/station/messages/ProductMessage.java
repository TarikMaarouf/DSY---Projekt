package org.example.station.messages;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Pattern;

import java.util.List;

public record ProductMessage(
        @NotBlank @Pattern(regexp = "PART_PACKAGE|HALF_ANIMAL") String productType,
        @NotEmpty List<@NotBlank String> trayNumbers) {
}
