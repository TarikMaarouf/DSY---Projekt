package org.example.traceability;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;

@Entity
public class Tray {

    @Id
    @GeneratedValue
    private Long id;

    // Nummeret på den fysiske bakke, fx "B-17". Station 2 og 3 kender bakken på nummeret.
    @Column(unique = true)
    private String trayNumber;

    private String partType;

    private double maxWeight;

    protected Tray() {
    }

    public Tray(String trayNumber, String partType, double maxWeight) {
        this.trayNumber = trayNumber;
        this.partType = partType;
        this.maxWeight = maxWeight;
    }

    public Long getId() { return id; }
    public String getTrayNumber() { return trayNumber; }
    public String getPartType() { return partType; }
    public double getMaxWeight() { return maxWeight; }
}
