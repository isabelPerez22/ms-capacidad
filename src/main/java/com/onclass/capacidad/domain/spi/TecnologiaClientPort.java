package com.onclass.capacidad.domain.spi;

import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Set;

public interface TecnologiaClientPort {

    /**
     * Retorna, de los ids dados, los que corresponden a tecnologías existentes.
     */
    Mono<Set<Long>> findExistingIds(List<Long> ids);
}
