package com.seguros.polizas.service;

import com.seguros.polizas.domain.enums.EstadoPoliza;
import com.seguros.polizas.domain.enums.TipoPoliza;
import com.seguros.polizas.dto.request.RenovacionRequest;
import com.seguros.polizas.dto.response.PolizaResponse;

import java.util.List;

public interface PolizaService {

    List<PolizaResponse> listar(TipoPoliza tipo, EstadoPoliza estado);

    PolizaResponse renovar(Long id, RenovacionRequest request);

    PolizaResponse cancelar(Long id);
}
