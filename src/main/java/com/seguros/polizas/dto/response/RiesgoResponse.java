package com.seguros.polizas.dto.response;

import com.seguros.polizas.domain.enums.EstadoRiesgo;

import java.math.BigDecimal;

public record RiesgoResponse(
        Long id,
        Long polizaId,
        String nombreArrendatario,
        String direccionInmueble,
        BigDecimal valorCanonRiesgo,
        EstadoRiesgo estado
) {}
