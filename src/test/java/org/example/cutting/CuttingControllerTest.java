package org.example.cutting;

import org.example.animal.Animal;
import org.example.animal.AnimalRepository;
import org.example.traceability.PartRepository;
import org.example.traceability.ProductRepository;
import org.example.traceability.Tray;
import org.example.traceability.TrayRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class CuttingControllerTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private AnimalRepository animalRepository;
    @Autowired private TrayRepository trayRepository;
    @Autowired private PartRepository partRepository;
    @Autowired private ProductRepository productRepository;

    @BeforeEach
    void setUp() {
        cleanUp();
        animalRepository.save(new Animal("DK-1", LocalDate.of(2026, 11, 20), 110.0, "Hansens Gård"));
        trayRepository.save(new Tray("B-1", "skinke", 20.0));
    }

    @AfterEach
    void cleanUp() {
        productRepository.deleteAll();
        partRepository.deleteAll();
        trayRepository.deleteAll();
        animalRepository.deleteAll();
    }

    private String part(String animal, String type, double weight, String tray) {
        return """
                {"animalRegistrationNumber":"%s","partType":"%s","weight":%s,"trayNumber":"%s"}
                """.formatted(animal, type, weight, tray);
    }

    @Test
    void createTrayReturns201AndLocation() throws Exception {
        mockMvc.perform(post("/trays").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"trayNumber":"B-2","partType":"ribben","maxWeight":15.0}
                                """))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "http://localhost/trays/B-2"))
                .andExpect(jsonPath("$.currentWeight").value(0.0));
    }

    @Test
    void createExistingTrayReturns409() throws Exception {
        mockMvc.perform(post("/trays").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"trayNumber":"B-1","partType":"skinke","maxWeight":20.0}
                                """))
                .andExpect(status().isConflict());
    }

    @Test
    void registerPartReturns201AndFillsTray() throws Exception {
        mockMvc.perform(post("/parts").contentType(MediaType.APPLICATION_JSON).content(part("DK-1", "skinke", 8.5, "B-1")))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.animalRegistrationNumber").value("DK-1"))
                .andExpect(jsonPath("$.trayNumber").value("B-1"));

        mockMvc.perform(get("/trays/B-1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.currentWeight").value(8.5))
                .andExpect(jsonPath("$.partCount").value(1));
    }

    @Test
    void partOfWrongTypeReturns409() throws Exception {
        mockMvc.perform(post("/parts").contentType(MediaType.APPLICATION_JSON).content(part("DK-1", "ribben", 4.0, "B-1")))
                .andExpect(status().isConflict());
    }

    @Test
    void partThatOverfillsTrayReturns409() throws Exception {
        mockMvc.perform(post("/parts").contentType(MediaType.APPLICATION_JSON).content(part("DK-1", "skinke", 15.0, "B-1")))
                .andExpect(status().isCreated());
        mockMvc.perform(post("/parts").contentType(MediaType.APPLICATION_JSON).content(part("DK-1", "skinke", 6.0, "B-1")))
                .andExpect(status().isConflict());
    }

    @Test
    void partFromUnknownAnimalReturns404() throws Exception {
        mockMvc.perform(post("/parts").contentType(MediaType.APPLICATION_JSON).content(part("UKENDT", "skinke", 5.0, "B-1")))
                .andExpect(status().isNotFound());
    }

    @Test
    void partInUnknownTrayReturns404() throws Exception {
        mockMvc.perform(post("/parts").contentType(MediaType.APPLICATION_JSON).content(part("DK-1", "skinke", 5.0, "B-99")))
                .andExpect(status().isNotFound());
    }

    @Test
    void invalidPartReturns400() throws Exception {
        mockMvc.perform(post("/parts").contentType(MediaType.APPLICATION_JSON).content(part("", "skinke", -1, "B-1")))
                .andExpect(status().isBadRequest());
    }
}
