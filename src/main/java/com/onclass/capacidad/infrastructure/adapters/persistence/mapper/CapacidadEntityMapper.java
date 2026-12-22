package com.onclass.capacidad.infrastructure.adapters.persistence.mapper;

import com.onclass.capacidad.domain.model.Capacidad;
import com.onclass.capacidad.infrastructure.adapters.persistence.entity.CapacidadEntity;
import com.onclass.capacidad.infrastructure.adapters.persistence.entity.CapacidadTecnologiaEntity;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class CapacidadEntityMapper {

    public CapacidadEntity toEntity(Capacidad capacidad) {
        return new CapacidadEntity(capacidad.id(), capacidad.nombre(), capacidad.descripcion());
    }

    public List<CapacidadTecnologiaEntity> toAsociaciones(Long capacidadId, List<Long> tecnologiaIds) {
        return tecnologiaIds.stream()
                .map(tecnologiaId -> new CapacidadTecnologiaEntity(capacidadId, tecnologiaId))
                .toList();
    }

    public Capacidad toModel(CapacidadEntity entity, List<Long> tecnologiaIds) {
        return Capacidad.builder()
                .id(entity.id())
                .nombre(entity.nombre())
                .descripcion(entity.descripcion())
                .tecnologiaIds(tecnologiaIds)
                .build();
    }
}
