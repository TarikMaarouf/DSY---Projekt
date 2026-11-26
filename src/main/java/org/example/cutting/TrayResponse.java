package org.example.cutting;

public record TrayResponse(
        String trayNumber,
        String partType,
        double maxWeight,
        double currentWeight,
        long partCount) {
}
