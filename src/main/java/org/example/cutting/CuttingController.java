package org.example.cutting;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;

@RestController
@Tag(name = "Station 2: Trays and parts", description = "Opskæring: dele registreres og lægges i bakker")
public class CuttingController {

    private final CuttingService service;

    public CuttingController(CuttingService service) {
        this.service = service;
    }

    @PostMapping("/trays")
    @Operation(summary = "Tag en ny bakke i brug til én slags dele")
    public ResponseEntity<TrayResponse> createTray(@Valid @RequestBody TrayRequest request) {
        TrayResponse tray = service.createTray(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{trayNumber}").buildAndExpand(tray.trayNumber()).toUri();
        return ResponseEntity.created(location).body(tray);
    }

    @GetMapping("/trays/{trayNumber}")
    @Operation(summary = "Hent en bakke med dens nuværende vægt")
    public TrayResponse getTray(@PathVariable String trayNumber) {
        return service.getTray(trayNumber);
    }

    @PostMapping("/parts")
    @Operation(summary = "Registrer en del af et dyr og læg den i en bakke")
    public ResponseEntity<PartResponse> registerPart(@Valid @RequestBody PartRequest request) {
        PartResponse part = service.registerPart(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(part.id()).toUri();
        return ResponseEntity.created(location).body(part);
    }

    @GetMapping("/parts/{id}")
    @Operation(summary = "Hent én del")
    public PartResponse getPart(@PathVariable Long id) {
        return service.getPart(id);
    }
}
