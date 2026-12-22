package com.onclass.capacidad.domain.spi;

import com.onclass.capacidad.domain.model.Capacidad;
import reactor.core.publisher.Mono;

public interface CapacidadPersistencePort {

    /**
     * Guarda la capacidad y sus asociaciones con tecnologías de forma atómica.
     */
    Mono<Capacidad> save(Capacidad capacidad);
}
