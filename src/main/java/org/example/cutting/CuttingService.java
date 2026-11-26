package org.example.cutting;

import jakarta.validation.Valid;
import org.example.animal.Animal;
import org.example.animal.AnimalNotFoundException;
import org.example.animal.AnimalRepository;
import org.example.common.ConflictException;
import org.example.common.NotFoundException;
import org.example.traceability.Part;
import org.example.traceability.PartRepository;
import org.example.traceability.Tray;
import org.example.traceability.TrayRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

// Station 2: dyr skæres i dele, og delene lægges i bakker.
// Regler: en bakke har kun én slags dele, og den må ikke blive tungere end sin maksimale vægt.
@Service
@Validated
public class CuttingService {

    private final AnimalRepository animalRepository;
    private final TrayRepository trayRepository;
    private final PartRepository partRepository;

    public CuttingService(AnimalRepository animalRepository, TrayRepository trayRepository,
                          PartRepository partRepository) {
        this.animalRepository = animalRepository;
        this.trayRepository = trayRepository;
        this.partRepository = partRepository;
    }

    @Transactional
    public TrayResponse createTray(@Valid TrayRequest request) {
        if (trayRepository.existsByTrayNumber(request.trayNumber())) {
            throw new ConflictException("Tray already exists: " + request.trayNumber());
        }
        Tray tray = trayRepository.save(new Tray(request.trayNumber(), request.partType(), request.maxWeight()));
        return toResponse(tray);
    }

    public boolean trayExists(String trayNumber) {
        return trayRepository.existsByTrayNumber(trayNumber);
    }

    @Transactional
    public PartResponse registerPart(@Valid PartRequest request) {
        Animal animal = animalRepository.findById(request.animalRegistrationNumber())
                .orElseThrow(() -> new AnimalNotFoundException(request.animalRegistrationNumber()));
        Tray tray = findTray(request.trayNumber());

        if (!tray.getPartType().equals(request.partType())) {
            throw new ConflictException("Tray " + tray.getTrayNumber() + " only holds " + tray.getPartType()
                    + ", not " + request.partType());
        }
        double used = partRepository.totalWeightInTray(tray);
        if (used + request.weight() > tray.getMaxWeight()) {
            throw new ConflictException("Tray " + tray.getTrayNumber() + " is full: " + used + " of "
                    + tray.getMaxWeight() + " kg used, the part weighs " + request.weight() + " kg");
        }

        Part part = partRepository.save(new Part(request.partType(), request.weight(), animal, tray));
        return PartResponse.from(part);
    }

    @Transactional(readOnly = true)
    public TrayResponse getTray(String trayNumber) {
        return toResponse(findTray(trayNumber));
    }

    @Transactional(readOnly = true)
    public PartResponse getPart(Long id) {
        return partRepository.findById(id)
                .map(PartResponse::from)
                .orElseThrow(() -> new NotFoundException("Part not found: " + id));
    }

    private Tray findTray(String trayNumber) {
        return trayRepository.findByTrayNumber(trayNumber)
                .orElseThrow(() -> new NotFoundException("Tray not found: " + trayNumber));
    }

    private TrayResponse toResponse(Tray tray) {
        return new TrayResponse(tray.getTrayNumber(), tray.getPartType(), tray.getMaxWeight(),
                partRepository.totalWeightInTray(tray), partRepository.countByTray(tray));
    }
}
