package com.onclass.capacidad.infrastructure.entrypoints.dto;

import java.time.Instant;

public record ErrorResponse(String code, String message, Instant timestamp) {
}
