package com.seguros.polizas.service;

import com.seguros.polizas.dto.request.RiesgoRequest;
import com.seguros.polizas.dto.response.RiesgoResponse;

import java.util.List;

public interface RiesgoService {

    List<RiesgoResponse> listarPorPoliza(Long polizaId);

    RiesgoResponse agregarRiesgo(Long polizaId, RiesgoRequest request);

    RiesgoResponse cancelarRiesgo(Long riesgoId);
}
