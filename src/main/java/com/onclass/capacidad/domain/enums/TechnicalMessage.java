package com.onclass.capacidad.domain.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum TechnicalMessage {

    INVALID_REQUEST("CAP-400", "La solicitud no es válida", 400),
    CAPACIDAD_ALREADY_EXISTS("CAP-409", "La capacidad ya existe", 409),
    INVALID_NOMBRE("CAP-400-1", "El nombre es obligatorio y máximo 50 caracteres", 400),
    INVALID_DESCRIPCION("CAP-400-2", "La descripción es obligatoria y máximo 90 caracteres", 400),
    TECNOLOGIAS_MIN("CAP-400-3", "La capacidad debe tener mínimo 3 tecnologías", 400),
    TECNOLOGIAS_MAX("CAP-400-4", "La capacidad puede tener máximo 20 tecnologías", 400),
    TECNOLOGIAS_DUPLICADAS("CAP-400-5", "No se permiten tecnologías repetidas", 400),
    INVALID_PAGINACION("CAP-400-6", "page debe ser mínimo 0 y size debe estar entre 1 y 50", 400),
    INVALID_ORDEN("CAP-400-7", "sortBy admite nombre o cantidadTecnologias y direction admite asc o desc", 400),
    INVALID_IDS("CAP-400-8", "El parámetro ids es obligatorio y solo admite números separados por comas", 400),
    TECNOLOGIA_NOT_FOUND("CAP-404-1", "Una o más tecnologías no existen", 404),
    CAPACIDAD_NOT_FOUND("CAP-404-2", "Capacidad no encontrada", 404),
    TECNOLOGIA_SERVICE_ERROR("CAP-503", "Error al comunicarse con el servicio de tecnología", 503),
    INTERNAL_ERROR("CAP-500", "Error interno del servicio", 500);

    private final String code;
    private final String message;
    private final int httpStatus;
}
