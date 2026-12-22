package com.onclass.capacidad.infrastructure.adapters.persistence.mapper;

import com.onclass.capacidad.domain.model.Capacidad;
import com.onclass.capacidad.infrastructure.adapters.persistence.entity.CapacidadEntity;
import com.onclass.capacidad.infrastructure.adapters.persistence.entity.CapacidadTecnologiaEntity;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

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

    /**
     * Une cada capacidad con sus asociaciones y conserva el orden de las capacidades recibidas.
     */
    public List<Capacidad> toModels(List<CapacidadEntity> entities, List<CapacidadTecnologiaEntity> asociaciones) {
        Map<Long, List<Long>> tecnologiaIdsPorCapacidad = asociaciones.stream()
                .collect(Collectors.groupingBy(CapacidadTecnologiaEntity::capacidadId,
                        Collectors.mapping(CapacidadTecnologiaEntity::tecnologiaId, Collectors.toList())));
        return entities.stream()
                .map(entity -> toModel(entity, tecnologiaIdsPorCapacidad.get(entity.id())))
                .toList();
    }
}
