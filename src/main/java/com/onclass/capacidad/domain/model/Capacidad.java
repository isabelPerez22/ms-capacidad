package com.onclass.capacidad.domain.model;

import lombok.Builder;

import java.util.List;

@Builder(toBuilder = true)
public record Capacidad(Long id, String nombre, String descripcion, List<Long> tecnologiaIds) {

    public static final int LONGITUD_MAXIMA_NOMBRE = 50;
    public static final int LONGITUD_MAXIMA_DESCRIPCION = 90;
    public static final int MINIMO_TECNOLOGIAS = 3;
    public static final int MAXIMO_TECNOLOGIAS = 20;

    public Capacidad {
        // toList() copia sin rechazar nulos: un id nulo se reporta al validar, no al construir
        tecnologiaIds = tecnologiaIds == null ? List.of() : tecnologiaIds.stream().toList();
    }
}
