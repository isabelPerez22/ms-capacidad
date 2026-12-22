package com.onclass.capacidad.infrastructure.entrypoints.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

@Schema(description = "Capacidad registrada")
public record CapacidadResponse(
        @Schema(example = "1") Long id,
        @Schema(example = "Backend Java") String nombre,
        @Schema(example = "Desarrollo de servicios reactivos con Java") String descripcion,
        @Schema(example = "[1, 2, 3]") List<Long> tecnologiaIds) {
}
