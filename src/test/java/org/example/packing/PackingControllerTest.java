package org.example.packing;

import org.example.animal.Animal;
import org.example.animal.AnimalRepository;
import org.example.traceability.Part;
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
class PackingControllerTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private AnimalRepository animalRepository;
    @Autowired private TrayRepository trayRepository;
    @Autowired private PartRepository partRepository;
    @Autowired private ProductRepository productRepository;

    @BeforeEach
    void setUp() {
        cleanUp();
        Animal a1 = animalRepository.save(new Animal("DK-1", LocalDate.of(2026, 11, 20), 110.0, "Hansens Gård"));
        Animal a2 = animalRepository.save(new Animal("DK-2", LocalDate.of(2026, 11, 20), 98.0, "Jensens Gård"));
        Tray ham = trayRepository.save(new Tray("B-1", "skinke", 20.0));
        Tray ribs = trayRepository.save(new Tray("B-2", "ribben", 15.0));
        trayRepository.save(new Tray("B-3", "skinke", 20.0)); // tom bakke
        partRepository.save(new Part("skinke", 8.5, a1, ham));
        partRepository.save(new Part("ribben", 4.0, a2, ribs));
    }

    @AfterEach
    void cleanUp() {
        productRepository.deleteAll();
        partRepository.deleteAll();
        trayRepository.deleteAll();
        animalRepository.deleteAll();
    }

    private String product(String type, String trays) {
        return """
                {"productType":"%s","trayNumbers":[%s]}
                """.formatted(type, trays);
    }

    @Test
    void partPackageReturns201AndCanBeRead() throws Exception {
        String location = mockMvc.perform(post("/products").contentType(MediaType.APPLICATION_JSON)
                        .content(product("PART_PACKAGE", "\"B-1\"")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.trayNumbers[0]").value("B-1"))
                .andReturn().getResponse().getHeader("Location");

        mockMvc.perform(get(location))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.productType").value("PART_PACKAGE"));
    }

    @Test
    void partPackageWithTwoKindsOfPartsReturns409() throws Exception {
        mockMvc.perform(post("/products").contentType(MediaType.APPLICATION_JSON)
                        .content(product("PART_PACKAGE", "\"B-1\",\"B-2\"")))
                .andExpect(status().isConflict());
    }

    @Test
    void halfAnimalWithAllExpectedPartsReturns201() throws Exception {
        mockMvc.perform(post("/products").contentType(MediaType.APPLICATION_JSON)
                        .content(product("HALF_ANIMAL", "\"B-1\",\"B-2\"")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.trayNumbers.length()").value(2));
    }

    @Test
    void halfAnimalMissingAPartReturns409() throws Exception {
        mockMvc.perform(post("/products").contentType(MediaType.APPLICATION_JSON)
                        .content(product("HALF_ANIMAL", "\"B-1\"")))
                .andExpect(status().isConflict());
    }

    @Test
    void productFromEmptyTrayReturns409() throws Exception {
        mockMvc.perform(post("/products").contentType(MediaType.APPLICATION_JSON)
                        .content(product("PART_PACKAGE", "\"B-3\"")))
                .andExpect(status().isConflict());
    }

    @Test
    void productFromUnknownTrayReturns404() throws Exception {
        mockMvc.perform(post("/products").contentType(MediaType.APPLICATION_JSON)
                        .content(product("PART_PACKAGE", "\"B-99\"")))
                .andExpect(status().isNotFound());
    }

    @Test
    void unknownProductTypeReturns400() throws Exception {
        mockMvc.perform(post("/products").contentType(MediaType.APPLICATION_JSON)
                        .content(product("WHOLE_COW", "\"B-1\"")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void unknownProductReturns404() throws Exception {
        mockMvc.perform(get("/products/999999"))
                .andExpect(status().isNotFound());
    }
}
