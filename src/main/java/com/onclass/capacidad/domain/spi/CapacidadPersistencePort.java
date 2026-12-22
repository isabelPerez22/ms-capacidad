package com.onclass.capacidad.domain.spi;

import com.onclass.capacidad.domain.model.Capacidad;
import com.onclass.capacidad.domain.model.ConsultaCapacidades;
import com.onclass.capacidad.domain.model.Pagina;
import reactor.core.publisher.Mono;

import java.util.List;

public interface CapacidadPersistencePort {

    /**
     * Guarda la capacidad y sus asociaciones con tecnologías de forma atómica.
     */
    Mono<Capacidad> save(Capacidad capacidad);

    /**
     * Retorna la página solicitada, ya ordenada. Los empates se resuelven por id ascendente.
     */
    Mono<Pagina<Capacidad>> findPage(ConsultaCapacidades consulta);

    /**
     * Busca las capacidades con los ids dados, con los ids de sus tecnologías; las que no existen se omiten.
     */
    Mono<List<Capacidad>> findAllByIds(List<Long> ids);

    /**
     * Retorna los ids de las tecnologías asociadas a las capacidades dadas y a ninguna otra.
     */
    Mono<List<Long>> findTecnologiaIdsHuerfanas(List<Long> capacidadIds);

    /**
     * Borra las capacidades y sus asociaciones con tecnologías; las que no existen se ignoran.
     * Son varias sentencias: para que sea atómico debe ejecutarse dentro de {@link TransaccionPort}.
     */
    Mono<Void> deleteAllByIds(List<Long> ids);
}
