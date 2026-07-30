package com.example.complaints.api;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ComplaintControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void zwracaDecyzjeAutomatycznaDlaMalejKwoty() throws Exception {
        mockMvc.perform(post("/api/complaints")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "orderNumber": "ORD-1002",
                                  "amount": 89.90,
                                  "reason": "Słuchawki nie łączą się z telefonem",
                                  "purchaseDate": "%s"
                                }""".formatted(LocalDate.now().minusDays(2))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("APPROVED"))
                .andExpect(jsonPath("$.decisionSource").value("AUTOMATIC_RULES"));
    }

    @Test
    void kierujeDrogaReklamacjeZeSlabymPowodemDoCzlowieka() throws Exception {
        mockMvc.perform(post("/api/complaints")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "orderNumber": "ORD-1003",
                                  "amount": 3499.00,
                                  "reason": "Nie podoba mi się ten telewizor, chcę zwrot pieniędzy",
                                  "purchaseDate": "%s"
                                }""".formatted(LocalDate.now().minusDays(20))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING_MANUAL_REVIEW"))
                .andExpect(jsonPath("$.decisionSource").value("AI_AGENT"))
                .andExpect(jsonPath("$.agentTrace").isArray());
    }

    @Test
    void odrzucaNiepoprawneZgloszenie() throws Exception {
        mockMvc.perform(post("/api/complaints")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "orderNumber": "",
                                  "amount": -5,
                                  "reason": "",
                                  "purchaseDate": "2999-01-01"
                                }"""))
                .andExpect(status().isBadRequest());
    }

    @Test
    void udostepniaKolejkeDoWeryfikacjiRecznej() throws Exception {
        mockMvc.perform(get("/api/complaints").param("status", "PENDING_MANUAL_REVIEW"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());
    }

    @Test
    void zwraca404DlaNieistniejacejReklamacji() throws Exception {
        mockMvc.perform(get("/api/complaints/999999"))
                .andExpect(status().isNotFound());
    }
}
