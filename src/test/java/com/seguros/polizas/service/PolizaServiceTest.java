package com.seguros.polizas.service;

import com.seguros.polizas.domain.entity.Poliza;
import com.seguros.polizas.domain.entity.Riesgo;
import com.seguros.polizas.domain.enums.EstadoPoliza;
import com.seguros.polizas.domain.enums.EstadoRiesgo;
import com.seguros.polizas.domain.enums.TipoPoliza;
import com.seguros.polizas.dto.request.RenovacionRequest;
import com.seguros.polizas.dto.response.PolizaResponse;
import com.seguros.polizas.exception.BusinessRuleException;
import com.seguros.polizas.exception.PolizaNotFoundException;
import com.seguros.polizas.integration.CoreIntegrationService;
import com.seguros.polizas.mapper.PolizaMapper;
import com.seguros.polizas.repository.PolizaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("Tests unitarios del servicio de pólizas")
class PolizaServiceTest {

    @Mock
    private PolizaRepository polizaRepository;

    @Mock
    private PolizaMapper polizaMapper;

    @Mock
    private CoreIntegrationService coreIntegrationService;

    @InjectMocks
    private PolizaServiceImpl polizaService;

    private Poliza polizaActiva;
    private Poliza polizaCancelada;
    private PolizaResponse polizaResponseMock;

    @BeforeEach
    void setUp() {
        polizaActiva = Poliza.builder()
                .id(1L)
                .tipo(TipoPoliza.INDIVIDUAL)
                .estado(EstadoPoliza.ACTIVA)
                .tomador("Juan García")
                .asegurado("Juan García")
                .beneficiario("Inmobiliaria ABC")
                .canonMensual(new BigDecimal("1000000.00"))
                .prima(new BigDecimal("12000000.00"))
                .vigenciaInicio(LocalDate.of(2024, 1, 1))
                .vigenciaFin(LocalDate.of(2024, 12, 31))
                .riesgos(new ArrayList<>())
                .build();

        polizaCancelada = Poliza.builder()
                .id(2L)
                .tipo(TipoPoliza.INDIVIDUAL)
                .estado(EstadoPoliza.CANCELADA)
                .tomador("Pedro López")
                .asegurado("Pedro López")
                .beneficiario("Finca Raíz S.A.")
                .canonMensual(new BigDecimal("800000.00"))
                .prima(new BigDecimal("4800000.00"))
                .vigenciaInicio(LocalDate.of(2023, 1, 1))
                .vigenciaFin(LocalDate.of(2023, 6, 30))
                .riesgos(new ArrayList<>())
                .build();

        polizaResponseMock = new PolizaResponse(1L, TipoPoliza.INDIVIDUAL, EstadoPoliza.RENOVADA,
                "Juan García", "Juan García", "Inmobiliaria ABC",
                new BigDecimal("1092800.00"), new BigDecimal("13113600.00"),
                LocalDate.of(2025, 1, 1), LocalDate.of(2025, 12, 31), 0);
    }

    @Test
    @DisplayName("Renovar póliza cancelada debe lanzar BusinessRuleException")
    void renovar_polizaCancelada_lanzaExcepcion() {
        when(polizaRepository.findById(2L)).thenReturn(Optional.of(polizaCancelada));

        RenovacionRequest request = new RenovacionRequest(new BigDecimal("9.28"));

        assertThatThrownBy(() -> polizaService.renovar(2L, request))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("CANCELADA");

        verify(polizaRepository, never()).save(any());
        verify(coreIntegrationService, never()).notificarRenovacion(any());
    }

    @Test
    @DisplayName("Renovar póliza activa debe calcular nuevo canon correctamente con IPC")
    void renovar_polizaActiva_calculaCanonCorrectamente() {
        when(polizaRepository.findById(1L)).thenReturn(Optional.of(polizaActiva));
        when(polizaRepository.save(any(Poliza.class))).thenReturn(polizaActiva);
        when(polizaMapper.toResponse(any(Poliza.class))).thenReturn(polizaResponseMock);

        RenovacionRequest request = new RenovacionRequest(new BigDecimal("9.28"));
        polizaService.renovar(1L, request);

        // 1.000.000 * (1 + 9.28/100) = 1.092.800
        assertThat(polizaActiva.getCanonMensual()).isEqualByComparingTo("1092800.00");
        assertThat(polizaActiva.getEstado()).isEqualTo(EstadoPoliza.RENOVADA);
        verify(coreIntegrationService).notificarRenovacion(1L);
    }

    @Test
    @DisplayName("Renovar póliza activa debe actualizar el período de vigencia correctamente")
    void renovar_polizaActiva_actualizaVigencia() {
        when(polizaRepository.findById(1L)).thenReturn(Optional.of(polizaActiva));
        when(polizaRepository.save(any(Poliza.class))).thenReturn(polizaActiva);
        when(polizaMapper.toResponse(any(Poliza.class))).thenReturn(polizaResponseMock);

        RenovacionRequest request = new RenovacionRequest(new BigDecimal("5.00"));
        polizaService.renovar(1L, request);

        // Vigencia original: 2024-01-01 al 2024-12-31 = 12 meses (fin tratado como inclusivo)
        // Nueva vigencia: nuevoInicio=2025-01-01, nuevoFin=2025-01-01 + 12 meses - 1 día = 2025-12-31
        assertThat(polizaActiva.getVigenciaInicio()).isEqualTo(LocalDate.of(2025, 1, 1));
        assertThat(polizaActiva.getVigenciaFin()).isEqualTo(LocalDate.of(2025, 12, 31));
    }

    @Test
    @DisplayName("Cancelar póliza debe cambiar estado de póliza y todos sus riesgos a CANCELADO")
    void cancelar_polizaConRiesgos_cancelaTodo() {
        Riesgo riesgo1 = Riesgo.builder().id(1L).estado(EstadoRiesgo.ACTIVO).poliza(polizaActiva).build();
        Riesgo riesgo2 = Riesgo.builder().id(2L).estado(EstadoRiesgo.ACTIVO).poliza(polizaActiva).build();
        polizaActiva.getRiesgos().addAll(List.of(riesgo1, riesgo2));

        when(polizaRepository.findById(1L)).thenReturn(Optional.of(polizaActiva));
        when(polizaRepository.save(any(Poliza.class))).thenReturn(polizaActiva);
        when(polizaMapper.toResponse(any(Poliza.class))).thenReturn(polizaResponseMock);

        polizaService.cancelar(1L);

        assertThat(polizaActiva.getEstado()).isEqualTo(EstadoPoliza.CANCELADA);
        assertThat(riesgo1.getEstado()).isEqualTo(EstadoRiesgo.CANCELADO);
        assertThat(riesgo2.getEstado()).isEqualTo(EstadoRiesgo.CANCELADO);
        verify(coreIntegrationService).notificarCancelacionPoliza(1L);
    }

    @Test
    @DisplayName("Cancelar póliza inexistente debe lanzar PolizaNotFoundException")
    void cancelar_polizaInexistente_lanzaExcepcion() {
        when(polizaRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> polizaService.cancelar(99L))
                .isInstanceOf(PolizaNotFoundException.cla