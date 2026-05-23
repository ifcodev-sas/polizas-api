package com.seguros.polizas.integration;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.Map;

@Slf4j
@Service
public class CoreIntegrationServiceImpl implements CoreIntegrationService {

    private final RestClient restClient;

    public CoreIntegrationServiceImpl(@Value("${core.mock.url:http://localhost:8080}") String coreBaseUrl) {
        this.restClient = RestClient.builder()
                .baseUrl(coreBaseUrl)
                .build();
    }

    @Override
    public void notificarRenovacion(Long polizaId) {
        enviarEvento("RENOVACION", polizaId);
    }

    @Override
    public void notificarCancelacionPoliza(Long polizaId) {
        enviarEvento("CANCELACION_POLIZA", polizaId);
    }

    @Override
    public void notificarCancelacionRiesgo(Long riesgoId, Long polizaId) {
        log.info("Notificando cancelación de riesgo {} a CORE para póliza {}", riesgoId, polizaId);
        enviarEvento("CANCELACION_RIESGO", polizaId);
    }

    private void enviarEvento(String evento, Long polizaId) {
        try {
            log.info("Enviando evento {} al CORE para póliza {}", evento, polizaId);
            restClient.post()
                    .uri("/core-mock/evento")
                    .body(Map.of("evento", evento, "polizaId", polizaId))
                    .retrieve()
                    .toBodilessEntity();
            log.info("Evento {} enviado exitosamente al CORE para póliza {}", evento, polizaId);
        } catch (Exception ex) {
            log.error("Error al enviar evento {} al CORE para póliza {}: {}", evento, polizaId, ex.getMessage());
        }
    }
}
