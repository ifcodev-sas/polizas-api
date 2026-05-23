package com.seguros.polizas.mapper;

import com.seguros.polizas.domain.entity.Riesgo;
import com.seguros.polizas.dto.response.RiesgoResponse;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;

@Mapper(componentModel = "spring")
public interface RiesgoMapper {

    @Mapping(target = "polizaId", source = "poliza.id")
    RiesgoResponse toResponse(Riesgo riesgo);

    List<RiesgoResponse> toResponseList(List<Riesgo> riesgos);
}
