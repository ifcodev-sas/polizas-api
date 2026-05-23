package com.seguros.polizas.exception;

public class PolizaNotFoundException extends RuntimeException {

    public PolizaNotFoundException(Long id) {
        super("Póliza no encontrada con id: " + id);
    }
}
