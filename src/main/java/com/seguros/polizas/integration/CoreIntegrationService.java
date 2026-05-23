package com.seguros.polizas.integration;

public interface CoreIntegrationService {

    void notificarRenovacion(Long polizaId);

    void notificarCancelacionPoliza(Long polizaId);

    void notificarCancelacionRiesgo(Long riesgoId, Long polizaId);
}
