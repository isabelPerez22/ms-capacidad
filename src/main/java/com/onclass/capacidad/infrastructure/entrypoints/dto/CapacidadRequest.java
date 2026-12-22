package com.onclass.capacidad.infrastructure.entrypoints.dto;

import com.onclass.capacidad.domain.model.Capacidad;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

@Schema(description = "Datos para registrar una capacidad")
public record CapacidadRequest(
        @Schema(description = "Nombre de la capacidad", example = "Backend Java",
                maxLength = Capacidad.LONGITUD_MAXIMA_NOMBRE, requiredMode = Schema.RequiredMode.REQUIRED)
        String nombre,
        @Schema(description = "Descripción de la capacidad", example = "Desarrollo de servicios reactivos con Java",
                maxLength = Capacidad.LONGITUD_MAXIMA_DESCRIPCION, requiredMode = Schema.RequiredMode.REQUIRED)
        String descripcion,
        @ArraySchema(
                arraySchema = @Schema(description = "Ids de las tecnologías asociadas, sin repetir",
                        example = "[1, 2, 3]", requiredMode = Schema.RequiredMode.REQUIRED),
                minItems = Capacidad.MINIMO_TECNOLOGIAS, maxItems = Capacidad.MAXIMO_TECNOLOGIAS, uniqueItems = true)
        List<Long> tecnologiaIds) {
}
