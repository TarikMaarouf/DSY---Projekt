package org.example.packing;

import org.example.traceability.Product;
import org.example.traceability.Tray;

import java.util.List;

public record ProductResponse(
        Long id,
        String productType,
        List<String> trayNumbers) {

    public static ProductResponse from(Product product) {
        return new ProductResponse(product.getId(), product.getProductType(),
                product.getTrays().stream().map(Tray::getTrayNumber).toList());
    }
}
