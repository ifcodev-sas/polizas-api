package com.seguros.polizas.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;

public record RenovacionRequest(
        @NotNull(message = "El IPC es obligatorio")
        @Positive(message = "El IPC debe ser un valor positivo")
        BigDecimal ipc
) {}
