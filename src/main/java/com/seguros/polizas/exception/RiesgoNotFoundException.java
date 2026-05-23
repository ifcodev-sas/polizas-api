package com.seguros.polizas.exception;

public class RiesgoNotFoundException extends RuntimeException {

    public RiesgoNotFoundException(Long id) {
        super("Riesgo no encontrado con id: " + id);
    }
}
