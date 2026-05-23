package com.seguros.polizas.service;

import com.seguros.polizas.domain.entity.Poliza;
import com.seguros.polizas.domain.entity.Riesgo;
import com.seguros.polizas.domain.enums.EstadoPoliza;
import com.seguros.polizas.domain.enums.EstadoRiesgo;
import com.seguros.polizas.domain.enums.TipoPoliza;
import com.seguros.polizas.domain.valueobject.Vigencia;
import com.seguros.polizas.dto.request.RenovacionRequest;
import com.seguros.polizas.dto.response.PolizaResponse;
import com.seguros.polizas.exception.BusinessRuleException;
import com.seguros.polizas.exception.PolizaNotFoundException;
import com.seguros.polizas.integration.CoreIntegrationService;
import com.seguros.polizas.mapper.PolizaMapper;
import com.seguros.polizas.repository.PolizaRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class PolizaServiceImpl implements PolizaService {

    private static final BigDecimal CIEN = BigDecimal.valueOf(100);

    private final PolizaRepository polizaRepository;
    private final PolizaMapper polizaMapper;
    private final CoreIntegrationService coreIntegrationService;

    @Override
    @Transactional(readOnly = true)
    public List<PolizaResponse> listar(TipoPoliza tipo, EstadoPoliza estado) {
        log.info("Listando pólizas - tipo: {}, estado: {}", tipo, estado);
        List<Poliza> polizas;
        if (tipo != null && estado != null) {
            polizas = polizaRepository.findByTipoAndEstado(tipo, estado);
        } else if (tipo != null) {
            polizas = polizaRepository.findByTipo(tipo);
        } else if (estado != null) {
            polizas = polizaRepository.findByEstado(estado);
        } else {
            polizas = polizaRepository.findAll();
        }
        return polizaMapper.toResponseList(polizas);
    }

    @Override
    @Transactional
    public PolizaResponse renovar(Long id, RenovacionRequest request) {
        log.info("Renovando póliza {} con IPC {}%", id, request.ipc());
        Poliza poliza = polizaRepository.findById(id)
                .orElseThrow(() -> new PolizaNotFoundException(id));

        if (poliza.getEstado() == EstadoPoliza.CANCELADA) {
            log.warn("Intento de renovar póliza cancelada: {}", id);
            throw new BusinessRuleException("No se puede renovar una póliza en estado CANCELADA");
        }

        BigDecimal factor = BigDecimal.ONE.add(request.ipc().divide(CIEN, 4, RoundingMode.HALF_UP));
        BigDecimal nuevoCanon = poliza.getCanonMensual().multiply(factor).setScale(2, RoundingMode.HALF_UP);

        Vigencia vigenciaActual = new Vigencia(poliza.getVigenciaInicio(), poliza.getVigenciaFin());
        Vigencia nuevaVigencia = vigenciaActual.renovar();
        BigDecimal nuevaPrima = nuevoCanon.multiply(BigDecimal.valueOf(nuevaVigencia.meses())).setScale(2, RoundingMode.HALF_UP);

        poliza.setCanonMensual(nuevoCanon);
        poliza.setPrima(nuevaPrima);
        poliza.setVigenciaInicio(nuevaVigencia.inicio());
        poliza.setVigenciaFin(nuevaVigencia.fin());
        poliza.setEstado(EstadoPoliza.RENOVADA);

        Poliza renovada = polizaRepository.save(poliza);
        log.info("Póliza {} renovada exitosamente. Nuevo canon: {}, Nueva prima: {}", id, nuevoCanon, nuevaPrima);

        coreIntegrationService.notificarRenovacion(id);
        return polizaMapper.toResponse(renovada);
    }

    @Override
    @Transactional
    public PolizaResponse cancelar(Long id) {
        log.info("Cancelando póliza {}", id);
        Poliza poliza = polizaRepository.findById(id)
                .orElseThrow(() -> new PolizaNotFoundException(id));

        poliza.setEstado(EstadoPoliza.CANCELADA);
        for (Riesgo riesgo : poliza.getRiesgos()) {
            riesgo.setEstado(EstadoRiesgo.CANCELADO);
        }

        Poliza cancelada = polizaRepository.save(poliza);
        log.info("Póliza {} cancelada. Riesgos cancelados: {}", id, poliza.getRiesgos().size());

        coreIntegrationService.notificarCancelacionPoliza(id);
        return polizaMapper.toResponse(cancelada);
    }
}
