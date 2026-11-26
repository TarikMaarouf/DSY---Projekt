package org.example.animal;

import org.example.common.NotFoundException;

public class AnimalNotFoundException extends NotFoundException {

    public AnimalNotFoundException(String registrationNumber) {
        super("Animal not found: " + registrationNumber);
    }
}
