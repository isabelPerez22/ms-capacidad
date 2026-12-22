package com.onclass.capacidad.domain.usecase;

import com.onclass.capacidad.domain.enums.TechnicalMessage;
import com.onclass.capacidad.domain.exception.BusinessException;
import com.onclass.capacidad.domain.model.ConsultaCapacidades;
import reactor.core.publisher.Mono;

final class ConsultaCapacidadesValidator {

    private ConsultaCapacidadesValidator() {
    }

    static Mono<ConsultaCapacidades> validar(ConsultaCapacidades consulta) {
        if (esPaginaInvalida(consulta.pagina()) || esTamanioInvalido(consulta.tamanio())) {
            return Mono.error(new BusinessException(TechnicalMessage.INVALID_PAGINACION));
        }
        if (consulta.campoOrden() == null || consulta.direccion() == null) {
            return Mono.error(new BusinessException(TechnicalMessage.INVALID_ORDEN));
        }
        return Mono.just(consulta);
    }

    private static boolean esPaginaInvalida(Integer pagina) {
        return pagina == null || pagina < ConsultaCapacidades.PAGINA_MINIMA;
    }

    private static boolean esTamanioInvalido(Integer tamanio) {
        return tamanio == null
                || tamanio < ConsultaCapacidades.TAMANIO_MINIMO
                || tamanio > ConsultaCapacidades.TAMANIO_MAXIMO;
    }
}
