package org.example.station;

import org.example.station.messages.PartMessage;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(Station2Controller.class)
@ActiveProfiles("station2")
class Station2ControllerTest {

    @Autowired private MockMvc mockMvc;
    @MockitoBean private StationPublisher publisher;

    @Test
    void validPartIsAcceptedAndPublished() throws Exception {
        when(publisher.publish(anyString(), any())).thenReturn(new PublishResult("SENT", 0));

        mockMvc.perform(post("/parts").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"animalRegistrationNumber":"DK-1","partType":"skinke","weight":8.5,"trayNumber":"B-1"}
                                """))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.status").value("SENT"));

        verify(publisher).publish("part.registered", new PartMessage("DK-1", "skinke", 8.5, "B-1"));
    }

    @Test
    void invalidPartIsRejectedAtTheStation() throws Exception {
        mockMvc.perform(post("/parts").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"animalRegistrationNumber":"","partType":"skinke","weight":-2,"trayNumber":"B-1"}
                                """))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(publisher);
    }
}
