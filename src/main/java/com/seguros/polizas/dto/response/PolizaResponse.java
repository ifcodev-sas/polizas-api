package com.seguros.polizas.dto.response;

import com.seguros.polizas.domain.enums.EstadoPoliza;
import com.seguros.polizas.domain.enums.TipoPoliza;

import java.math.BigDecimal;
import java.time.LocalDate;

public record PolizaResponse(
        Long id,
        TipoPoliza tipo,
        EstadoPoliza estado,
        String tomador,
        String asegurado,
        String beneficiario,
        BigDecimal canonMensual,
        BigDecimal prima,
        LocalDate vigenciaInicio,
        LocalDate vigenciaFin,
        int totalRiesgos
) {}
