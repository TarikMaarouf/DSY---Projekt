package org.example.traceability;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PartRepository extends JpaRepository<Part, Long> {

    // Hvor mange kg der allerede ligger i bakken
    @Query("select coalesce(sum(p.weight), 0) from Part p where p.tray = :tray")
    double totalWeightInTray(@Param("tray") Tray tray);

    long countByTray(Tray tray);
}
