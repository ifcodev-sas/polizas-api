package com.seguros.polizas.domain.valueobject;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

public record Vigencia(LocalDate inicio, LocalDate fin) {

    public Vigencia {
        if (inicio == null || fin == null) {
            throw new IllegalArgumentException("Las fechas de vigencia no pueden ser nulas");
        }
        if (!fin.isAfter(inicio)) {
            throw new IllegalArgumentException("La fecha de fin debe ser posterior a la fecha de inicio");
        }
    }

    /**
     * Calcula los meses de vigencia tratando la fecha fin como inclusiva.
     * Ejemplo: 2024-01-01 a 2024-12-31 = 12 meses (no 11).
     */
    public long meses() {
        return ChronoUnit.MONTHS.between(inicio, fin.plusDays(1));
    }

    /**
     * Genera una nueva vigencia del mismo pe