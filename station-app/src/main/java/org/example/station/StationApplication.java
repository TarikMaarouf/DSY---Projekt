package org.example.station;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

// Én app, der kan køre som hver af de tre stationer.
// Vælg station med en profil: --spring.profiles.active=station1 (eller station2, station3)
@SpringBootApplication
@EnableScheduling
public class StationApplication {

    public static void main(String[] args) {
        SpringApplication.run(StationApplication.class, args);
    }
}
