package com.onclass.capacidad.infrastructure.adapters.persistence.adapter;

import com.onclass.capacidad.domain.enums.TechnicalMessage;
import com.onclass.capacidad.domain.exception.TechnicalException;
import com.onclass.capacidad.domain.model.Capacidad;
import com.onclass.capacidad.domain.model.ConsultaCapacidades;
import com.onclass.capacidad.domain.model.Pagina;
import com.onclass.capacidad.domain.spi.CapacidadPersistencePort;
import com.onclass.capacidad.infrastructure.adapters.persistence.entity.CapacidadEntity;
import com.onclass.capacidad.infrastructure.adapters.persistence.entity.CapacidadTecnologiaEntity;
import com.onclass.capacidad.infrastructure.adapters.persistence.mapper.CapacidadEntityMapper;
import com.onclass.capacidad.infrastructure.adapters.persistence.repository.CapacidadEliminacionRepository;
import com.onclass.capacidad.infrastructure.adapters.persistence.repository.CapacidadPaginaRepository;
import com.onclass.capacidad.infrastructure.adapters.persistence.repository.CapacidadRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.NestedRuntimeException;
import org.springframework.data.domain.Sort;
import org.springframework.data.r2dbc.core.R2dbcEntityOperations;
import org.springframework.data.relational.core.query.Criteria;
import org.springframework.data.relational.core.query.Query;
import org.springframework.stereotype.Component;
import org.springframework.transaction.reactive.TransactionalOperator;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class CapacidadPersistenceAdapter implements CapacidadPersistencePort {

    private static final String CAPACIDAD_ID = "capacidadId";
    private static final String TECNOLOGIA_ID = "tecnologiaId";

    private final CapacidadRepository capacidadRepository;
    private final CapacidadPaginaRepository capacidadPaginaRepository;
    private final CapacidadEliminacionRepository capacidadEliminacionRepository;
    private final R2dbcEntityOperations entityOperations;
    private final CapacidadEntityMapper capacidadEntityMapper;
    private final TransactionalOperator transactionalOperator;

    @Override
    public Mono<Capacidad> save(Capacidad capacidad) {
        return capacidadRepository.save(capacidadEntityMapper.toEntity(capacidad))
                .flatMap(entity -> guardarAsociaciones(entity.id(), capacidad.tecnologiaIds())
                        .thenReturn(capacidadEntityMapper.toModel(entity, capacidad.tecnologiaIds())))
                .as(transactionalOperator::transactional)
                // Base común de los errores de acceso a datos y de transacción de Spring
                .onErrorMap(NestedRuntimeException.class, error -> aErrorInterno("guardar la capacidad", error));
    }

    @Override
    public Mono<Pagina<Capacidad>> findPage(ConsultaCapacidades consulta) {
        return Mono.zip(armarCapacidades(capacidadPaginaRepository.findPage(consulta)),
                        capacidadRepository.count(),
                        (contenido, total) -> new Pagina<>(contenido, consulta.pagina(), consulta.tamanio(), total))
                .onErrorMap(NestedRuntimeException.class, error -> aErrorInterno("listar las capacidades", error));
    }

    @Override
    public Mono<List<Capacidad>> findAllByIds(List<Long> ids) {
        return armarCapacidades(capacidadRepository.findAllById(ids))
                .onErrorMap(NestedRuntimeException.class, error -> aErrorInterno("consultar capacidades por ids", error));
    }

    @Override
    public Mono<List<Long>> findTecnologiaIdsHuerfanas(List<Long> capacidadIds) {
        return capacidadEliminacionRepository.findTecnologiaIdsHuerfanas(capacidadIds)
                .collectList()
                .onErrorMap(NestedRuntimeException.class, error -> aErrorInterno("buscar tecnologías huérfanas", error));
    }

    @Override
    public Mono<Void> deleteAllByIds(List<Long> ids) {
        return capacidadEliminacionRepository.deleteAllByIds(ids)
                .onErrorMap(NestedRuntimeException.class, error -> aErrorInterno("eliminar capacidades por ids", error));
    }

    private Mono<Void> guardarAsociaciones(Long capacidadId, List<Long> tecnologiaIds) {
        return Flux.fromIterable(capacidadEntityMapper.toAsociaciones(capacidadId, tecnologiaIds))
                .concatMap(asociacion -> entityOperations.insert(asociacion))
                .then();
    }

    private Mono<List<Capacidad>> armarCapacidades(Flux<CapacidadEntity> capacidades) {
        return capacidades
                .collectList()
                .filter(entities -> !entities.isEmpty())
                .flatMap(entities -> buscarAsociaciones(entities)
                        .map(asociaciones -> capacidadEntityMapper.toModels(entities, asociaciones)))
                .defaultIfEmpty(List.of());
    }

    private Mono<List<CapacidadTecnologiaEntity>> buscarAsociaciones(List<CapacidadEntity> capacidades) {
        List<Long> capacidadIds = capacidades.stream().map(CapacidadEntity::id).toList();
        Query consulta = Query.query(Criteria.where(CAPACIDAD_ID).in(capacidadIds)).sort(Sort.by(TECNOLOGIA_ID));
        return entityOperations.select(consulta, CapacidadTecnologiaEntity.class).collectList();
    }

    private static TechnicalException aErrorInterno(String operacion, NestedRuntimeException error) {
        log.error("Falló la base de datos al {}", operacion, error);
        return new TechnicalException(TechnicalMessage.INTERNAL_ERROR);
    }
}
