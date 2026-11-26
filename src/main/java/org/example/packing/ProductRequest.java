package org.example.packing;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Pattern;

import java.util.List;

// Station 3 pakker et produkt af dele fra en eller flere bakker
public record ProductRequest(
        @NotBlank @Pattern(regexp = "PART_PACKAGE|HALF_ANIMAL") String productType,
        @NotEmpty List<@NotBlank String> trayNumbers) {
}
