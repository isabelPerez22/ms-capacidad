package com.onclass.capacidad.infrastructure.entrypoints.mapper;

import com.onclass.capacidad.domain.model.Capacidad;
import com.onclass.capacidad.infrastructure.entrypoints.dto.CapacidadRequest;
import com.onclass.capacidad.infrastructure.entrypoints.dto.CapacidadResponse;
import org.springframework.stereotype.Component;

@Component
public class CapacidadDtoMapper {

    public Capacidad toModel(CapacidadRequest request) {
        return Capacidad.builder()
                .nombre(request.nombre())
                .descripcion(request.descripcion())
                .tecnologiaIds(request.tecnologiaIds())
                .build();
    }

    public CapacidadResponse toResponse(Capacidad capacidad) {
        return new CapacidadResponse(
                capacidad.id(), capacidad.nombre(), capacidad.descripcion(), capacidad.tecnologiaIds());
    }
}
