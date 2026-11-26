package org.example.packing;

import jakarta.validation.Valid;
import org.example.common.ConflictException;
import org.example.common.NotFoundException;
import org.example.traceability.PartRepository;
import org.example.traceability.Product;
import org.example.traceability.ProductRepository;
import org.example.traceability.Tray;
import org.example.traceability.TrayRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.util.List;
import java.util.Set;
import java.util.TreeSet;

// Station 3: produkter pakkes og registreres med reference til de bakker, delene kom fra.
// Det er den reference, recall (gRPC) bruger til at gå fra dyr til produkter.
@Service
@Validated
public class PackingService {

    private final TrayRepository trayRepository;
    private final PartRepository partRepository;
    private final ProductRepository productRepository;
    private final List<String> halfAnimalParts;

    public PackingService(TrayRepository trayRepository, PartRepository partRepository,
                          ProductRepository productRepository,
                          @Value("${app.half-animal-parts:skinke,ribben}") List<String> halfAnimalParts) {
        this.trayRepository = trayRepository;
        this.partRepository = partRepository;
        this.productRepository = productRepository;
        this.halfAnimalParts = halfAnimalParts;
    }

    @Transactional
    public ProductResponse registerProduct(@Valid ProductRequest request) {
        List<Tray> trays = request.trayNumbers().stream().distinct().map(this::findTray).toList();

        for (Tray tray : trays) {
            if (partRepository.countByTray(tray) == 0) {
                throw new ConflictException("Tray " + tray.getTrayNumber() + " is empty");
            }
        }

        Set<String> partTypes = new TreeSet<>();
        trays.forEach(tray -> partTypes.add(tray.getPartType()));

        if (request.productType().equals("PART_PACKAGE") && partTypes.size() != 1) {
            throw new ConflictException("A part package holds one kind of part, but the trays contain " + partTypes);
        }
        if (request.productType().equals("HALF_ANIMAL") && !partTypes.containsAll(halfAnimalParts)) {
            throw new ConflictException("Half an animal needs " + halfAnimalParts + ", but the trays contain " + partTypes);
        }

        Product product = productRepository.save(new Product(request.productType(), trays));
        return ProductResponse.from(product);
    }

    @Transactional(readOnly = true)
    public ProductResponse getProduct(Long id) {
        return productRepository.findById(id)
                .map(ProductResponse::from)
                .orElseThrow(() -> new NotFoundException("Product not found: " + id));
    }

    private Tray findTray(String trayNumber) {
        return trayRepository.findByTrayNumber(trayNumber)
                .orElseThrow(() -> new NotFoundException("Tray not found: " + trayNumber));
    }
}
