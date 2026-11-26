package org.example.packing;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;

@RestController
@RequestMapping("/products")
@Tag(name = "Station 3: Products", description = "Pakning: produkter registreres med reference til bakkerne")
public class PackingController {

    private final PackingService service;

    public PackingController(PackingService service) {
        this.service = service;
    }

    @PostMapping
    @Operation(summary = "Registrer et pakket produkt (PART_PACKAGE eller HALF_ANIMAL)")
    public ResponseEntity<ProductResponse> registerProduct(@Valid @RequestBody ProductRequest request) {
        ProductResponse product = service.registerProduct(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(product.id()).toUri();
        return ResponseEntity.created(location).body(product);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Hent ét produkt")
    public ProductResponse getProduct(@PathVariable Long id) {
        return service.getProduct(id);
    }
}
