package com.onclass.capacidad.infrastructure.adapters.persistence.adapter;

import com.onclass.capacidad.domain.enums.TechnicalMessage;
import com.onclass.capacidad.domain.exception.TechnicalException;
import com.onclass.capacidad.domain.model.Capacidad;
import com.onclass.capacidad.domain.spi.CapacidadPersistencePort;
import com.onclass.capacidad.infrastructure.adapters.persistence.mapper.CapacidadEntityMapper;
import com.onclass.capacidad.infrastructure.adapters.persistence.repository.CapacidadRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.NestedRuntimeException;
import org.springframework.data.r2dbc.core.R2dbcEntityOperations;
import org.springframework.stereotype.Component;
import org.springframework.transaction.reactive.TransactionalOperator;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class CapacidadPersistenceAdapter implements CapacidadPersistencePort {

    private final CapacidadRepository capacidadRepository;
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
                .onErrorMap(NestedRuntimeException.class, this::aErrorInterno);
    }

    private Mono<Void> guardarAsociaciones(Long capacidadId, List<Long> tecnologiaIds) {
        return Flux.fromIterable(capacidadEntityMapper.toAsociaciones(capacidadId, tecnologiaIds))
                .concatMap(asociacion -> entityOperations.insert(asociacion))
                .then();
    }

    private TechnicalException aErrorInterno(NestedRuntimeException error) {
        log.error("No se pudo guardar la capacidad", error);
        return new TechnicalException(TechnicalMessage.INTERNAL_ERROR);
    }
}
