package com.onclass.capacidad.infrastructure.adapters.persistence.entity;

import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Table;

@Table("capacidades")
public record CapacidadEntity(@Id Long id, String nombre, String descripcion) {
}
