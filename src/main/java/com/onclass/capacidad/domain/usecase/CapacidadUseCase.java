package com.onclass.capacidad.domain.usecase;

import com.onclass.capacidad.domain.api.CapacidadServicePort;
import com.onclass.capacidad.domain.enums.TechnicalMessage;
import com.onclass.capacidad.domain.exception.BusinessException;
import com.onclass.capacidad.domain.model.Capacidad;
import com.onclass.capacidad.domain.model.CapacidadDetalle;
import com.onclass.capacidad.domain.model.ConsultaCapacidades;
import com.onclass.capacidad.domain.model.Pagina;
import com.onclass.capacidad.domain.model.Tecnologia;
import com.onclass.capacidad.domain.spi.CapacidadPersistencePort;
import com.onclass.capacidad.domain.spi.TecnologiaClientPort;
import com.onclass.capacidad.domain.spi.TransaccionPort;
import lombok.RequiredArgsConstructor;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@RequiredArgsConstructor
public class CapacidadUseCase implements CapacidadServicePort {

    private static final String SEPARADOR_IDS = ", ";

    private final CapacidadPersistencePort capacidadPersistencePort;
    private final TecnologiaClientPort tecnologiaClientPort;
    private final TransaccionPort transaccionPort;

    @Override
    public Mono<Capacidad> registrarCapacidad(Capacidad capacidad) {
        return Mono.justOrEmpty(capacidad)
                .switchIfEmpty(Mono.error(() -> new BusinessException(TechnicalMessage.INVALID_REQUEST)))
                .map(CapacidadUseCase::normalizar)
                .flatMap(CapacidadValidator::validar)
                .flatMap(this::verificarTecnologiasExistentes)
                .flatMap(capacidadPersistencePort::save);
    }

    @Override
    public Mono<Pagina<CapacidadDetalle>> listarCapacidades(ConsultaCapacidades consulta) {
        return ConsultaCapacidadesValidator.validar(consulta)
                .flatMap(capacidadPersistencePort::findPage)
                .flatMap(pagina -> agregarTecnologias(pagina.contenido()).map(pagina::conContenido));
    }

    @Override
    public Mono<List<CapacidadDetalle>> consultarCapacidadesPorIds(List<Long> ids) {
        return validarIds(ids)
                .flatMap(capacidadPersistencePort::findAllByIds)
                .flatMap(this::agregarTecnologias);
    }

    @Override
    public Mono<Void> eliminarCapacidadesPorIds(List<Long> ids) {
        return validarIds(ids)
                .map(idsValidos -> idsValidos.stream().distinct().toList())
                .flatMap(idsUnicos -> transaccionPort.ejecutar(eliminarConHuerfanas(idsUnicos)));
    }

    // Las huérfanas se calculan antes de borrar, porque dependen de las asociaciones.
    // La llamada HTTP va dentro de la transacción a propósito: si falla, el borrado local se revierte.
    // Por eso su timeout es corto y no tiene reintentos: mientras dura, retiene la conexión y los bloqueos.
    private Mono<Void> eliminarConHuerfanas(List<Long> ids) {
        return capacidadPersistencePort.findTecnologiaIdsHuerfanas(ids)
                .flatMap(huerfanas -> capacidadPersistencePort.deleteAllByIds(ids)
                        .then(Mono.defer(() -> eliminarTecnologias(huerfanas))));
    }

    private Mono<Void> eliminarTecnologias(List<Long> ids) {
        return ids.isEmpty() ? Mono.empty() : tecnologiaClientPort.deleteAllByIds(ids);
    }

    private static Mono<List<Long>> validarIds(List<Long> ids) {
        if (ids == null || ids.isEmpty() || ids.stream().anyMatch(Objects::isNull)) {
            return Mono.error(new BusinessException(TechnicalMessage.INVALID_IDS));
        }
        return Mono.just(ids);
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

    private Mono<List<CapacidadDetalle>> agregarTecnologias(List<Capacidad> capacidades) {
        return buscarTecnologiasPorId(reunirTecnologiaIds(capacidades))
                .map(tecnologiasPorId -> capacidades.stream()
                        .map(capacidad -> crearDetalle(capacidad, tecnologiasPorId))
                        .toList());
    }

    private static List<Long> reunirTecnologiaIds(List<Capacidad> capacidades) {
        return capacidades.stream()
                .flatMap(capacidad -> capacidad.tecnologiaIds().stream())
                .distinct()
                .toList();
    }

    private Mono<Map<Long, Tecnologia>> buscarTecnologiasPorId(List<Long> ids) {
        if (ids.isEmpty()) {
            return Mono.just(Map.of());
        }
        return tecnologiaClientPort.findAllByIds(ids)
                .map(tecnologias -> tecnologias.stream()
                        .collect(Collectors.toMap(Tecnologia::id, Function.identity())));
    }

    private static CapacidadDetalle crearDetalle(Capacidad capacidad, Map<Long, Tecnologia> tecnologiasPorId) {
        List<Tecnologia> tecnologias = capacidad.tecnologiaIds().stream()
                .map(tecnologiasPorId::get)
                .filter(Objects::nonNull)
                .toList();
        return new CapacidadDetalle(capacidad.id(), capacidad.nombre(), capacidad.descripcion(), tecnologias);
    }
}
