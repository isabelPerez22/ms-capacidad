package com.onclass.capacidad.domain.api;

import com.onclass.capacidad.domain.model.Capacidad;
import com.onclass.capacidad.domain.model.CapacidadDetalle;
import com.onclass.capacidad.domain.model.ConsultaCapacidades;
import com.onclass.capacidad.domain.model.Pagina;
import reactor.core.publisher.Mono;

public interface CapacidadServicePort {

    Mono<Capacidad> registrarCapacidad(Capacidad capacidad);

    Mono<Pagina<CapacidadDetalle>> listarCapacidades(ConsultaCapacidades consulta);
}
