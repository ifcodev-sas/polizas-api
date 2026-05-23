package com.seguros.polizas.controller;

import com.seguros.polizas.dto.request.RiesgoRequest;
import com.seguros.polizas.dto.response.ApiResponse;
import com.seguros.polizas.dto.response.RiesgoResponse;
import com.seguros.polizas.service.RiesgoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
@Tag(name = "Riesgos", description = "Gestión de riesgos asociados a pólizas")
@SecurityRequirement(name = "ApiKey")
public class RiesgoController {

    private final RiesgoService riesgoService;

    @GetMapping("/api/v1/polizas/{polizaId}/riesgos")
    @Operation(summary = "Listar riesgos de una póliza", description = "Retorna los riesgos asociados a la póliza indicada.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Lista de riesgos"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Póliza no encontrada")
    })
    public ResponseEntity<ApiResponse<List<RiesgoResponse>>> listarRiesgos(@PathVariable Long polizaId) {
        return ResponseEntity.ok(ApiResponse.ok(riesgoService.listarPorPoliza(polizaId)));
    }

    @PostMapping("/api/v1/polizas/{polizaId}/riesgos")
    @Operation(summary = "Agregar riesgo a póliza", description = "Agrega un nuevo riesgo a una póliza COLECTIVA activa.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201", description = "Riesgo agregado exitosamente"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Póliza no encontrada"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "422", description = "Póliza de tipo INDIVIDUAL o en estado CANCELADA")
    })
    public ResponseEntity<ApiResponse<RiesgoResponse>> agregarRiesgo(
            @PathVariable Long polizaId,
            @Valid @RequestBody RiesgoRequest request) {
        RiesgoResponse response = riesgoService.agregarRiesgo(polizaId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(response, "Riesgo agregado exitosamente"));
    }

    @PostMapping("/api/v1/riesgos/{id}/cancelar")
    @Operation(summary = "Cancelar riesgo", description = "Cancela un riesgo específico.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Riesgo cancelado exitosamente"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Riesgo no encontrado")
    })
    public ResponseEntity<ApiResponse<RiesgoResponse>> cancelarRiesgo(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(riesgoService.cancelarRiesgo(id), "Riesgo cancelado exitosamente"));
    }
}
