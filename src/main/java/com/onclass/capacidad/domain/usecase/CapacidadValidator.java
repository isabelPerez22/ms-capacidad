package com.onclass.capacidad.domain.usecase;

import com.onclass.capacidad.domain.enums.TechnicalMessage;
import com.onclass.capacidad.domain.exception.BusinessException;
import com.onclass.capacidad.domain.model.Capacidad;
import reactor.core.publisher.Mono;

import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.function.Predicate;

/**
 * Reglas que debe cumplir una capacidad. Se reporta la primera que se incumpla, en el orden declarado.
 */
final class CapacidadValidator {

    private static final List<Regla> REGLAS = List.of(
            new Regla(TechnicalMessage.INVALID_NOMBRE,
                    capacidad -> esTextoInvalido(capacidad.nombre(), Capacidad.LONGITUD_MAXIMA_NOMBRE)),
            new Regla(TechnicalMessage.INVALID_DESCRIPCION,
                    capacidad -> esTextoInvalido(capacidad.descripcion(), Capacidad.LONGITUD_MAXIMA_DESCRIPCION)),
            new Regla(TechnicalMessage.TECNOLOGIAS_MIN,
                    capacidad -> capacidad.tecnologiaIds().size() < Capacidad.MINIMO_TECNOLOGIAS),
            new Regla(TechnicalMessage.TECNOLOGIAS_MAX,
                    capacidad -> capacidad.tecnologiaIds().size() > Capacidad.MAXIMO_TECNOLOGIAS),
            new Regla(TechnicalMessage.INVALID_REQUEST,
                    capacidad -> capacidad.tecnologiaIds().stream().anyMatch(Objects::isNull)),
            new Regla(TechnicalMessage.TECNOLOGIAS_DUPLICADAS,
                    capacidad -> tieneRepetidos(capacidad.tecnologiaIds())));

    private CapacidadValidator() {
    }

    static Mono<Capacidad> validar(Capacidad capacidad) {
        return REGLAS.stream()
                .filter(regla -> regla.seIncumple().test(capacidad))
                .findFirst()
                .map(regla -> Mono.<Capacidad>error(new BusinessException(regla.error())))
                .orElseGet(() -> Mono.just(capacidad));
    }

    private static boolean esTextoInvalido(String valor, int longitudMaxima) {
        return valor == null || valor.isEmpty() || valor.length() > longitudMaxima;
    }

    private static boolean tieneRepetidos(List<Long> ids) {
        return new HashSet<>(ids).size() < ids.size();
    }

    private record Regla(TechnicalMessage error, Predicate<Capacidad> seIncumple) {
    }
}
