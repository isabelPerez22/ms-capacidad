package com.onclass.capacidad.domain.model;

import java.util.List;

/** Capacidad con los datos de sus tecnologías, no solo sus ids. */
public record CapacidadDetalle(Long id, String nombre, String descripcion, List<Tecnologia> tecnologias) {

    public CapacidadDetalle {
        tecnologias = List.copyOf(tecnologias);
    }
}
