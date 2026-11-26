package org.example.messaging;

import org.example.animal.Animal;
import org.example.animal.AnimalRepository;
import org.example.common.ConflictException;
import org.example.cutting.PartRequest;
import org.example.cutting.TrayRequest;
import org.example.packing.ProductRequest;
import org.example.traceability.PartRepository;
import org.example.traceability.ProductRepository;
import org.example.traceability.TrayRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

// Testene kører uden RabbitMQ: de laver JSON om til objekter med samme converter som
// listeneren og kalder listener-metoderne direkte.
@SpringBootTest
@AutoConfigureMockMvc
class RegistrationListenerTest {

    @Autowired private RegistrationListener listener;
    @Autowired private MessageConverter messageConverter;
    @Autowired private AnimalRepository animalRepository;
    @Autowired private TrayRepository trayRepository;
    @Autowired private PartRepository partRepository;
    @Autowired private ProductRepository productRepository;

    @BeforeEach
    @AfterEach
    void cleanUp() {
        productRepository.deleteAll();
        partRepository.deleteAll();
        trayRepository.deleteAll();
        animalRepository.deleteAll();
    }

    // Sådan ser en besked ud, når den kommer fra en station: JSON med stationens eget klassenavn i headeren
    private Object fromStation(String json, Class<?> parameterType) {
        MessageProperties properties = new MessageProperties();
        properties.setContentType(MessageProperties.CONTENT_TYPE_JSON);
        properties.setHeader("__TypeId__", "org.example.station.SomeStationClass");
        properties.setInferredArgumentType(parameterType);
        return messageConverter.fromMessage(new Message(json.getBytes(StandardCharsets.UTF_8), properties));
    }

    @Test
    void jsonFromStationIsConvertedToTheListenersType() {
        Object animal = fromStation("""
                {"registrationNumber":"DK-7","arrivalDate":"2026-11-20","weight":101.5,"origin":"Hansens Gård"}
                """, Animal.class);

        Animal converted = assertInstanceOf(Animal.class, animal);
        assertEquals(LocalDate.of(2026, 11, 20), converted.getArrivalDate());
        assertEquals("Hansens Gård", converted.getOrigin());
    }

    @Test
    void wholeChainFromStationMessagesIsStored() {
        listener.onAnimalRegistered((Animal) fromStation("""
                {"registrationNumber":"DK-1","arrivalDate":"2026-11-20","weight":110.0,"origin":"Hansens Gård"}
                """, Animal.class));
        listener.onTrayCreated((TrayRequest) fromStation("""
                {"trayNumber":"B-1","partType":"skinke","maxWeight":20.0}
                """, TrayRequest.class));
        listener.onPartRegistered((PartRequest) fromStation("""
                {"animalRegistrationNumber":"DK-1","partType":"skinke","weight":8.5,"trayNumber":"B-1"}
                """, PartRequest.class));
        listener.onProductPacked((ProductRequest) fromStation("""
                {"productType":"PART_PACKAGE","trayNumbers":["B-1"]}
                """, ProductRequest.class));

        assertTrue(animalRepository.existsById("DK-1"));
        assertEquals(1, partRepository.count());
        assertEquals(1, productRepository.count());
        assertEquals(List.of("DK-1"), productRepository.findAnimalRegistrationNumbersByProductId(
                productRepository.findAll().getFirst().getId()));
    }

    @Test
    void sameAnimalTwiceIsIgnored() {
        Animal animal = new Animal("DK-1", LocalDate.of(2026, 11, 20), 110.0, "Hansens Gård");
        listener.onAnimalRegistered(animal);
        assertDoesNotThrow(() -> listener.onAnimalRegistered(animal));
        assertEquals(1, animalRepository.count());
    }

    @Test
    void partForTrayThatIsFullIsRejected() {
        listener.onAnimalRegistered(new Animal("DK-1", LocalDate.of(2026, 11, 20), 110.0, "Hansens Gård"));
        listener.onTrayCreated(new TrayRequest("B-1", "skinke", 10.0));

        // Exceptionen får Spring til at prøve igen og til sidst sende beskeden til backend.rejected
        assertThrows(ConflictException.class, () ->
                listener.onPartRegistered(new PartRequest("DK-1", "skinke", 12.0, "B-1")));
        assertEquals(0, partRepository.count());
    }
}
