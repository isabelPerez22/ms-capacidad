package com.onclass.capacidad.infrastructure.adapters.persistence.entity;

import org.springframework.data.relational.core.mapping.Table;

/** Sin {@code @Id}: la llave primaria es compuesta y las filas solo se insertan. */
@Table("capacidad_tecnologia")
public record CapacidadTecnologiaEntity(Long capacidadId, Long tecnologiaId) {
}
