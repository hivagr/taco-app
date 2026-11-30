package com.example.taco;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        // keep the simulated kitchen fast in tests
        "taco.preparation.min-millis=50",
        "taco.preparation.max-millis=100"
})
@AutoConfigureMockMvc
class TacoAppApplicationTests {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void placesAndListsOrders() throws Exception {
        mockMvc.perform(post("/api/orders")
                        .contentType("application/json")
                        .content("""
                                {"customerName":"Hidde","items":[{"tacoId":"birria","quantity":2},{"tacoId":"veggie","quantity":1}]}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.total").value(13.50))
                .andExpect(jsonPath("$.status").value("PREPARING"));

        mockMvc.perform(get("/api/orders"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].customerName").value("Hidde"));
    }

    @Test
    void rejectsUnknownTaco() throws Exception {
        mockMvc.perform(post("/api/orders")
                        .contentType("application/json")
                        .content("""
                                {"customerName":"Hidde","items":[{"tacoId":"sushi","quantity":1}]}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Unknown taco: sushi"));
    }

    @Test
    void rejectsInvalidRequest() throws Exception {
        mockMvc.perform(post("/api/orders")
                        .contentType("application/json")
                        .content("""
                                {"customerName":"","items":[]}
                                """))
                .andExpect(status().isBadRequest());
    }
}
