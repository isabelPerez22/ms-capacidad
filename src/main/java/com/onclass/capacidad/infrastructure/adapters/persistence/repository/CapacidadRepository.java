package com.onclass.capacidad.infrastructure.adapters.persistence.repository;

import com.onclass.capacidad.infrastructure.adapters.persistence.entity.CapacidadEntity;
import org.springframework.data.r2dbc.repository.R2dbcRepository;

public interface CapacidadRepository extends R2dbcRepository<CapacidadEntity, Long> {
}
