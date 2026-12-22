package com.onclass.capacidad.domain.spi;

import com.onclass.capacidad.domain.model.Capacidad;
import com.onclass.capacidad.domain.model.ConsultaCapacidades;
import com.onclass.capacidad.domain.model.Pagina;
import reactor.core.publisher.Mono;

public interface CapacidadPersistencePort {

    /**
     * Guarda la capacidad y sus asociaciones con tecnologías de forma atómica.
     */
    Mono<Capacidad> save(Capacidad capacidad);

    /**
     * Retorna la página solicitada, ya ordenada. Los empates se resuelven por id ascendente.
     */
    Mono<Pagina<Capacidad>> findPage(ConsultaCapacidades consulta);
}
