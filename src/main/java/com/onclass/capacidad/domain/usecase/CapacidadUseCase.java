package com.onclass.capacidad.domain.usecase;

import com.onclass.capacidad.domain.api.CapacidadServicePort;
import com.onclass.capacidad.domain.enums.TechnicalMessage;
import com.onclass.capacidad.domain.exception.BusinessException;
import com.onclass.capacidad.domain.model.Capacidad;
import com.onclass.capacidad.domain.spi.CapacidadPersistencePort;
import com.onclass.capacidad.domain.spi.TecnologiaClientPort;
import lombok.RequiredArgsConstructor;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@RequiredArgsConstructor
public class CapacidadUseCase implements CapacidadServicePort {

    private static final String SEPARADOR_IDS = ", ";

    private final CapacidadPersistencePort capacidadPersistencePort;
    private final TecnologiaClientPort tecnologiaClientPort;

    @Override
    public Mono<Capacidad> registrarCapacidad(Capacidad capacidad) {
        return Mono.justOrEmpty(capacidad)
                .switchIfEmpty(Mono.error(() -> new BusinessException(TechnicalMessage.INVALID_REQUEST)))
                .map(CapacidadUseCase::normalizar)
                .flatMap(CapacidadValidator::validar)
                .flatMap(this::verificarTecnologiasExistentes)
                .flatMap(capacidadPersistencePort::save);
    }

    private static Capacidad normalizar(Capacidad capacidad) {
        return capacidad.toBuilder()
                .nombre(recortar(capacidad.nombre()))
                .descripcion(recortar(capacidad.descripcion()))
                .build();
    }

    private static String recortar(String valor) {
        return valor == null ? null : valor.trim();
    }

    private Mono<Capacidad> verificarTecnologiasExistentes(Capacidad capacidad) {
        return tecnologiaClientPort.findExistingIds(capacidad.tecnologiaIds())
                .map(existentes -> buscarFaltantes(capacidad.tecnologiaIds(), existentes))
                .flatMap(faltantes -> faltantes.isEmpty()
                        ? Mono.just(capacidad)
                        : Mono.error(crearErrorTecnologiasInexistentes(faltantes)));
    }

    private static List<Long> buscarFaltantes(List<Long> solicitados, Set<Long> existentes) {
        return solicitados.stream()
                .filter(id -> !existentes.contains(id))
                .toList();
    }

    private static BusinessException crearErrorTecnologiasInexistentes(List<Long> faltantes) {
        String ids = faltantes.stream()
                .map(String::valueOf)
                .collect(Collectors.joining(SEPARADOR_IDS));
        return new BusinessException(TechnicalMessage.TECNOLOGIA_NOT_FOUND, ids);
    }
}
