package com.onclass.capacidad.domain.api;

import com.onclass.capacidad.domain.model.Capacidad;
import com.onclass.capacidad.domain.model.CapacidadDetalle;
import com.onclass.capacidad.domain.model.ConsultaCapacidades;
import com.onclass.capacidad.domain.model.Pagina;
import reactor.core.publisher.Mono;

import java.util.List;

public interface CapacidadServicePort {

    Mono<Capacidad> registrarCapacidad(Capacidad capacidad);

    Mono<Pagina<CapacidadDetalle>> listarCapacidades(ConsultaCapacidades consulta);

    /**
     * Retorna las capacidades encontradas con sus tecnologías; los ids que no existen se omiten.
     */
    Mono<List<CapacidadDetalle>> consultarCapacidadesPorIds(List<Long> ids);

    /**
     * Elimina las capacidades y las tecnologías que solo ellas usaban, todo o nada. Los ids que no existen se ignoran.
     */
    Mono<Void> eliminarCapacidadesPorIds(List<Long> ids);
}
