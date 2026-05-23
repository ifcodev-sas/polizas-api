package com.seguros.polizas.mock;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/core-mock")
@Tag(name = "CORE Mock", description = "Mock del sistema CORE para recepción de eventos")
public class CoreMockController {

    @PostMapping("/evento")
    @Operation(summary = "Recibir evento del CORE", description = "Endpoint mock que simula la recepción de eventos por el sistema CORE legado.")
    public ResponseEntity<Map<String, String>> recibirEvento(@RequestBody Map<String, Object> payload) {
        String evento = String.valueOf(payload.getOrDefault("evento", "DESCONOCIDO"));
        Object polizaId = payload.getOrDefault("polizaId", "N/A");
        log.info("[CORE-MOCK] Evento recibido: {} | polizaId: {} | timestamp: {}", evento, polizaId, LocalDateTime.now());
        return ResponseEntity.ok(Map.of("status", "RECIBIDO"));
    }
}
