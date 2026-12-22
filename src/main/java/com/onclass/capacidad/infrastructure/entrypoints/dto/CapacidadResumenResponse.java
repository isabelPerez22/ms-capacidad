package com.onclass.capacidad.infrastructure.entrypoints.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

@Schema(description = "Datos básicos de una capacidad con sus tecnologías")
public record CapacidadResumenResponse(
        @Schema(example = "1") Long id,
        @Schema(example = "Backend Java") String nombre,
        List<TecnologiaResponse> tecnologias) {
}
