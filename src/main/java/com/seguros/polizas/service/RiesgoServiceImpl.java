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
import com.seguros.polizas.exception.RiesgoNotFoundException;
import com.seguros.polizas.integration.CoreIntegrationService;
import com.seguros.polizas.mapper.RiesgoMapper;
import com.seguros.polizas.repository.PolizaRepository;
import com.seguros.polizas.repository.RiesgoRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class RiesgoServiceImpl implements RiesgoService {

    private final RiesgoRepository riesgoRepository;
    private final PolizaRepository polizaRepository;
    private final RiesgoMapper riesgoMapper;
    private final CoreIntegrationService coreIntegrationService;

    @Override
    @Transactional(readOnly = true)
    public List<RiesgoResponse> listarPorPoliza(Long polizaId) {
        log.info("Listando riesgos de la póliza {}", polizaId);
        if (!polizaRepository.existsById(polizaId)) {
            throw new PolizaNotFoundException(polizaId);
        }
        List<Riesgo> riesgos = riesgoRepository.findByPolizaId(polizaId);
        return riesgoMapper.toResponseList(riesgos);
    }

    @Override
    @Transactional
    public RiesgoResponse agregarRiesgo(Long polizaId, RiesgoRequest request) {
        log.info("Agregando riesgo a póliza {}", polizaId);
        Poliza poliza = polizaRepository.findById(polizaId)
                .orElseThrow(() -> new PolizaNotFoundException(polizaId));

        if (poliza.getTipo() == TipoPoliza.INDIVIDUAL) {
            log.warn("Intento de agregar riesgo a póliza INDIVIDUAL: {}", polizaId);
            throw new BusinessRuleException(
                    "No se puede agregar un riesgo a una póliza de tipo INDIVIDUAL. Solo las pólizas COLECTIVAS admiten múltiples riesgos."
            );
        }

        if (poliza.getEstado() == EstadoPoliza.CANCELADA) {
            log.warn("Intento de agregar riesgo a póliza CANCELADA: {}", polizaId);
            throw new BusinessRuleException("No se puede agregar un riesgo a una póliza en estado CANCELADA");
        }

        Riesgo riesgo = Riesgo.builder()
                .poliza(poliza)
                .nombreArrendatario(request.nombreArrendatario())
                .direccionInmueble(request.direccionInmueble())
                .valorCanonRiesgo(request.valorCanonRiesgo())
                .estado(EstadoRiesgo.ACTIVO)
                .build();

        Riesgo guardado = riesgoRepository.save(riesgo);
        log.info("Riesgo {} agregado a póliza {}", guardado.getId(), polizaId);
        return riesgoMapper.toResponse(guardado);
    }

    @Override
    @Transactional
    public RiesgoResponse cancelarRiesgo(Long riesgoId) {
        log.info("Cancelando riesgo {}", riesgoId);
        Riesgo riesgo = riesgoRepository.findById(riesgoId)
                .orElseThrow(() -> new RiesgoNotFoundException(riesgoId));

        riesgo.setEstado(EstadoRiesgo.CANCELADO);
        Riesgo cancelado = riesgoRepository.save(riesgo);
        log.info("Riesgo {} cancelado", riesgoId);

        coreIntegrationService.notificarCancelacionRiesgo(riesgoId, riesgo.getPoliza().getId());
        return riesgoMapper.toResponse(cancelado);
    }
}
