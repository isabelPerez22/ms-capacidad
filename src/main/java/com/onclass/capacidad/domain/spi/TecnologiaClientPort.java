package com.onclass.capacidad.domain.spi;

import com.onclass.capacidad.domain.model.Tecnologia;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Set;

public interface TecnologiaClientPort {

    /**
     * Retorna, de los ids dados, los que corresponden a tecnologías existentes.
     */
    Mono<Set<Long>> findExistingIds(List<Long> ids);

    /**
     * Busca en una sola llamada las tecnologías con los ids dados; las que no existen se omiten.
     */
    Mono<List<Tecnologia>> findAllByIds(List<Long> ids);

    /**
     * Borra las tecnologías con los ids dados; las que no existen se ignoran.
     */
    Mono<Void> deleteAllByIds(List<Long> ids);
}
