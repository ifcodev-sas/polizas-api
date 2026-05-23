package com.seguros.polizas.mapper;

import com.seguros.polizas.domain.entity.Poliza;
import com.seguros.polizas.dto.response.PolizaResponse;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;

@Mapper(componentModel = "spring")
public interface PolizaMapper {

    @Mapping(target = "totalRiesgos", expression = "java(poliza.getRiesgos().size())")
    PolizaResponse toResponse(Poliza poliza);

    List<PolizaResponse> toResponseList(List<Poliza> polizas);
}
