package com.seguros.polizas.controller;

import com.seguros.polizas.domain.enums.EstadoPoliza;
import com.seguros.polizas.domain.enums.TipoPoliza;
import com.seguros.polizas.dto.request.RenovacionRequest;
import com.seguros.polizas.dto.response.ApiResponse;
import com.seguros.polizas.dto.response.PolizaResponse;
import com.seguros.polizas.service.PolizaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/polizas")
@RequiredArgsConstructor
@Tag(name = "Pólizas", description = "Gestión de pólizas de seguros de arrendamiento")
@SecurityRequirement(name = "ApiKey")
public class PolizaController {

    private final PolizaService polizaService;

    @GetMapping
    @Operation(summary = "Listar pólizas", description = "Retorna todas las pólizas. Opcionalmente filtra por tipo y/o estado.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Lista de pólizas"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "API Key inválida o ausente")
    })
    public ResponseEntity<ApiResponse<List<PolizaResponse>>> listar(
            @Parameter(description = "Filtrar por tipo: INDIVIDUAL o COLECTIVA")
            @RequestParam(required = false) TipoPoliza tipo,
            @Parameter(description = "Filtrar por estado: ACTIVA, CANCELADA o RENOVADA")
            @RequestParam(required = false) EstadoPoliza estado) {
        return ResponseEntity.ok(ApiResponse.ok(polizaService.listar(tipo, estado)));
    }

    @PostMapping("/{id}/renovar")
    @Operation(summary = "Renovar póliza", description = "Renueva la póliza ajustando el canon según el IPC proporcionado.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Póliza renovada exitosamente"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "IPC inválido"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Póliza no encontrada"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "422", description = "La póliza está cancelada")
    })
    public ResponseEntity<ApiResponse<PolizaResponse>> renovar(
            @PathVariable Long id,
            @Valid @RequestBody RenovacionRequest request) {
        return ResponseEntity.ok(ApiResponse.ok(polizaService.renovar(id, request), "Póliza renovada exitosamente"));
    }

    @PostMapping("/{id}/cancelar")
    @Operation(summary = "Cancelar póliza", description = "Cancela la póliza y todos sus riesgos asociados.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Póliza cancelada exitosamente"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Póliza no encontrada")
    })
    public ResponseEntity<ApiResponse<PolizaResponse>> cancelar(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(polizaService.cancelar(id), "Póliza cancelada exitosamente"));
    }
}
