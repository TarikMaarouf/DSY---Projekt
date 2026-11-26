package org.example.cutting;

import org.example.traceability.Part;

public record PartResponse(
        Long id,
        String partType,
        double weight,
        String animalRegistrationNumber,
        String trayNumber) {

    public static PartResponse from(Part part) {
        return new PartResponse(part.getId(), part.getPartType(), part.getWeight(),
                part.getAnimal().getRegistrationNumber(), part.getTray().getTrayNumber());
    }
}
