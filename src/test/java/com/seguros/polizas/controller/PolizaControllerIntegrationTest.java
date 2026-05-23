package com.seguros.polizas.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.seguros.polizas.dto.request.RenovacionRequest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DisplayName("Tests de integración del controlador de pólizas")
class PolizaControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private static final String API_KEY = "123456";
    private static final String API_KEY_HEADER = "x-api-key";

    @Test
    @DisplayName("GET /api/v1/polizas sin API Key debe retornar 401")
    void listar_sinApiKey_retorna401() throws Exception {
        mockMvc.perform(get("/api/v1/polizas"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    @DisplayName("GET /api/v1/polizas con API Key válida debe retornar 200")
    void listar_conApiKey_retorna200() throws Exception {
        mockMvc.perform(get("/api/v1/polizas")
                        .header(API_KEY_HEADER, API_KEY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data").isArray());
    }

    @Test
    @DisplayName("GET /api/v1/polizas?tipo=INDIVIDUAL debe filtrar correctamente")
    void listar_filtrandoPorTipoIndividual_retornaFiltradas() throws Exception {
        mockMvc.perform(get("/api/v1/polizas")
                        .header(API_KEY_HEADER, API_KEY)
                        .param("tipo", "INDIVIDUAL"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data[*].tipo").value(org.hamcrest.Matchers.everyItem(org.hamcrest.Matchers.is("INDIVIDUAL"))));
    }

    @Test
    @DisplayName("POST /api/v1/polizas/3/renovar para póliza cancelada debe retornar 422")
    void renovar_polizaCancelada_retorna422() throws Exception {
        RenovacionRequest request = new RenovacionRequest(new BigDecimal("9.28"));

        mockMvc.perform(post("/api/v1/polizas/3/renovar")
                        .header(API_KEY_HEADER, API_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.status").value(422))
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("CANCELADA")));
    }

    @Test
    @DisplayName("POST /api/v1/polizas/1/renovar con IPC válido debe retornar 200")
    void renovar_polizaActiva_retorna200() throws Exception {
        RenovacionRequest request = new RenovacionRequest(new BigDecimal("5.00"));

        mockMvc.perform(post("/api/v1/polizas/1/renovar")
                        .header(API_KEY_HEADER, API_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.estado").value("RENOVADA"));
    }

    @Test
    @DisplayName("GET /api/v1/polizas/999/riesgos para póliza inexistente debe retornar 404")
    void listarRiesgos_polizaInexistente_retorna404() throws Exception {
        mockMvc.perform(get("/api/v1/polizas/999/riesgos")
                        .header(API_KEY_HEADER, API_KEY))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    @DisplayName("POST /api/v1/polizas/1/riesgos en póliza INDIVIDUAL debe retornar 422")
    void agregarRiesgo_polizaIndividual_retorna422() throws Exception {
        String body = """
                {
                  "nombreArrendatario": "Test Arrendatario",
                  "direccionInmueble": "Calle 1 # 2-3",
                  "valorCanonRiesgo": 500000.00
                }
                """;

        mockMvc.perform(post("/api/v1/polizas/1/riesgos")
                        .header(API_KEY_HEADER, API_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("INDIVIDUAL")));
    }

    @Test
    @DisplayName("POST /core-mock/evento no requiere API Key y retorna RECIBIDO")
    void coreMock_sinApiKey_retorna200() throws Exception {
        String body = """
                {
                  "evento": "ACTUALIZACION",
                  "polizaId": 555
                }
                """;

        mockMvc.perform(post("/core-mock/evento")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("RECIBIDO"));
    }
}
