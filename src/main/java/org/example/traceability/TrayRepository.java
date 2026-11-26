package org.example.traceability;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface TrayRepository extends JpaRepository<Tray, Long> {

    Optional<Tray> findByTrayNumber(String trayNumber);

    boolean existsByTrayNumber(String trayNumber);
}
