package com.seguros.polizas.service;

import com.seguros.polizas.domain.entity.Poliza;
import com.seguros.polizas.domain.entity.Riesgo;
import com.seguros.polizas.domain.enums.EstadoPoliza;
import com.seguros.polizas.domain.enums.EstadoRiesgo;
import com.seguros.polizas.domain.enums.TipoPoliza;
import com.seguros.polizas.dto.request.RiesgoRequest;
import com.seguros.polizas.dto.response.RiesgoResponse;
import com.seguros.polizas.exception.BusinessRuleException;
import com.seguros.polizas.exception.PolizaNotFoundException;
import com.seguros.polizas.integration.CoreIntegrationService;
import com.seguros.polizas.mapper.RiesgoMapper;
import com.seguros.polizas.repository.PolizaRepository;
import com.seguros.polizas.repository.RiesgoRepository;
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
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("Tests unitarios del servicio de riesgos")
class RiesgoServiceTest {

    @Mock
    private RiesgoRepository riesgoRepository;

    @Mock
    private PolizaRepository polizaRepository;

    @Mock
    private RiesgoMapper riesgoMapper;

    @Mock
    private CoreIntegrationService coreIntegrationService;

    @InjectMocks
    private RiesgoServiceImpl riesgoService;

    private Poliza polizaIndividual;
    private Poliza polizaColectiva;
    private Poliza polizaCancelada;
    private RiesgoRequest riesgoRequest;

    @BeforeEach
    void setUp() {
        polizaIndividual = Poliza.builder()
                .id(1L)
                .tipo(TipoPoliza.INDIVIDUAL)
                .estado(EstadoPoliza.ACTIVA)
                .tomador("Ana Martínez")
                .asegurado("Ana Martínez")
                .beneficiario("Propietario S.A.")
                .canonMensual(new BigDecimal("900000.00"))
                .prima(new BigDecimal("10800000.00"))
                .vigenciaInicio(LocalDate.of(2024, 1, 1))
                .vigenciaFin(LocalDate.of(2024, 12, 31))
                .riesgos(new ArrayList<>())
                .build();

        polizaColectiva = Poliza.builder()
                .id(2L)
                .tipo(TipoPoliza.COLECTIVA)
                .estado(EstadoPoliza.ACTIVA)
                .tomador("Inmobiliaria Central Ltda.")
                .beneficiario("Arrendadores Asociados")
                .canonMensual(new BigDecimal("2000000.00"))
                .prima(new BigDecimal("24000000.00"))
                .vigenciaInicio(LocalDate.of(2024, 1, 1))
                .vigenciaFin(LocalDate.of(2024, 12, 31))
                .riesgos(new ArrayList<>())
                .build();

        polizaCancelada = Poliza.builder()
                .id(3L)
                .tipo(TipoPoliza.COLECTIVA)
                .estado(EstadoPoliza.CANCELADA)
                .tomador("Inmobiliaria Sur")
                .beneficiario("Propietarios Unidos")
                .canonMensual(new BigDecimal("1500000.00"))
                .prima(new BigDecimal("9000000.00"))
                .vigenciaInicio(LocalDate.of(2023, 1, 1))
                .vigenciaFin(LocalDate.of(2023, 6, 30))
                .riesgos(new ArrayList<>())
                .build();

        riesgoRequest = new RiesgoRequest("Luis Pérez", "Calle 50 # 20-30", new BigDecimal("750000.00"));
    }

    @Test
    @DisplayName("Agregar riesgo a póliza INDIVIDUAL debe lanzar BusinessRuleException")
    void agregarRiesgo_polizaIndividual_lanzaExcepcion() {
        when(polizaRepository.findById(1L)).thenReturn(Optional.of(polizaIndividual));

        assertThatThrownBy(() -> riesgoService.agregarRiesgo(1L, riesgoRequest))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("INDIVIDUAL");

        verify(riesgoRepository, never()).save(any());
    }

    @Test
    @DisplayName("Agregar riesgo a póliza CANCELADA debe lanzar BusinessRuleException")
    void agregarRiesgo_polizaCancelada_lanzaExcepcion() {
        when(polizaRepository.findById(3L)).thenReturn(Optional.of(polizaCancelada));

        assertThatThrownBy(() -> riesgoService.agregarRiesgo(3L, riesgoRequest))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("CANCELADA");

        verify(riesgoRepository, never()).save(any());
    }

    @Test
    @DisplayName("Agregar riesgo a póliza COLECTIVA activa debe guardarlo exitosamente")
    void agregarRiesgo_polizaColectiva_exitoso() {
        Riesgo riesgoGuardado = Riesgo.builder()
                .id(10L)
                .poliza(polizaColectiva)
                .nombreArrendatario("Luis Pérez")
                .direccionInmueble("Calle 50 # 20-30")
                .valorCanonRiesgo(new BigDecimal("750000.00"))
                .estado(EstadoRiesgo.ACTIVO)
                .build();

        RiesgoResponse responseEsperado = new RiesgoResponse(10L, 2L, "Luis Pérez",
                "Calle 50 # 20-30", new BigDecimal("750000.00"), EstadoRiesgo.ACTIVO);

        when(polizaRepository.findById(2L)).thenReturn(Optional.of(polizaColectiva));
        when(riesgoRepository.save(any(Riesgo.class))).thenReturn(riesgoGuardado);
        when(riesgoMapper.toResponse(riesgoGuardado)).thenReturn(responseEsperado);

        RiesgoResponse resultado = riesgoService.agregarRiesgo(2L, riesgoRequest);

        assertThat(resultado).isNotNull();
        assertThat(resultado.id()).isEqualTo(10L);
        assertThat(resultado.estado()).isEqualTo(EstadoRiesgo.ACTIVO);
        verify(riesgoRepository).save(any(Riesgo.class));
    }

    @Test
    @DisplayName("Listar riesgos de póliza inexistente debe lanzar PolizaNotFoundException")
    void listarRiesgos_polizaInexistente_lanzaExcepcion() {
        when(polizaRepository.existsById(99L)).thenReturn(false);

        assertThatThrownBy(() -> riesgoService.listarPorPoliza(99L))
                .isInstanceOf(PolizaNotFoundException.class)
                .hasMessageContaining("99");
    }
}
