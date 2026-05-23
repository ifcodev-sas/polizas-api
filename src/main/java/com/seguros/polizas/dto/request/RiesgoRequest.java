package com.seguros.polizas.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;

public record RiesgoRequest(
        @NotBlank(message = "El nombre del arrendatario es obligatorio")
        String nombreArrendatario,

        @NotBlank(message = "La dirección del inmueble es obligatoria")
        String direccionInmueble,

        @NotNull(message = "El valor del canon del riesgo es obligatorio")
        @Positive(message = "El valor del canon debe ser positivo")
        BigDecimal valorCanonRiesgo
) {}
