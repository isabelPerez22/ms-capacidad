package com.onclass.capacidad.infrastructure.entrypoints.handler;

import com.onclass.capacidad.domain.api.CapacidadServicePort;
import com.onclass.capacidad.domain.enums.TechnicalMessage;
import com.onclass.capacidad.domain.exception.BusinessException;
import com.onclass.capacidad.domain.model.ConsultaCapacidades;
import com.onclass.capacidad.infrastructure.entrypoints.dto.CapacidadRequest;
import com.onclass.capacidad.infrastructure.entrypoints.dto.CapacidadResponse;
import com.onclass.capacidad.infrastructure.entrypoints.dto.ListadoParametros;
import com.onclass.capacidad.infrastructure.entrypoints.mapper.CapacidadDtoMapper;
import com.onclass.capacidad.infrastructure.entrypoints.mapper.ListadoDtoMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.server.ServerRequest;
import org.springframework.web.reactive.function.server.ServerResponse;
import reactor.core.publisher.Mono;

import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class CapacidadHandler {

    public static final String PARAMETRO_IDS = "ids";
    private static final String SIN_IDS = "";

    private final CapacidadServicePort capacidadServicePort;
    private final CapacidadDtoMapper capacidadDtoMapper;
    private final ListadoDtoMapper listadoDtoMapper;
    private final ErrorHandlerUtil errorHandlerUtil;

    public Mono<ServerResponse> registrarCapacidad(ServerRequest request) {
        return request.bodyToMono(CapacidadRequest.class)
                .switchIfEmpty(Mono.error(() -> new BusinessException(TechnicalMessage.INVALID_REQUEST)))
                .map(capacidadDtoMapper::toModel)
                .flatMap(capacidadServicePort::registrarCapacidad)
                .doOnNext(capacidad -> log.info("Capacidad registrada con id {}", capacidad.id()))
                .map(capacidadDtoMapper::toResponse)
                .flatMap(this::crearRespuestaCreada)
                .onErrorResume(errorHandlerUtil::handleError);
    }
//todo
    public Mono<ServerResponse> listarCapacidades(ServerRequest request) {
        return Mono.fromSupplier(() -> leerConsulta(request))
                .flatMap(capacidadServicePort::listarCapacidades)
                .map(listadoDtoMapper::toResponse)
                .flatMap(CapacidadHandler::crearRespuestaOk)
                .onErrorResume(errorHandlerUtil::handleError);
    }

    public Mono<ServerResponse> consultarCapacidadesPorIds(ServerRequest request) {
        return leerIds(request)
                .flatMap(capacidadServicePort::consultarCapacidadesPorIds)
                .map(listadoDtoMapper::toResumenResponse)
                .flatMap(CapacidadHandler::crearRespuestaOk)
                .onErrorResume(errorHandlerUtil::handleError);
    }

    public Mono<ServerResponse> eliminarCapacidadesPorIds(ServerRequest request) {
        return leerIds(request)
                .flatMap(capacidadServicePort::eliminarCapacidadesPorIds)
                .then(Mono.defer(() -> ServerResponse.noContent().build()))
                .onErrorResume(errorHandlerUtil::handleError);
    }

    private Mono<List<Long>> leerIds(ServerRequest request) {
        return Mono.fromSupplier(() -> listadoDtoMapper.toIds(request.queryParam(PARAMETRO_IDS).orElse(SIN_IDS)));
    }

    private ConsultaCapacidades leerConsulta(ServerRequest request) {
        return listadoDtoMapper.toConsulta(
                request.queryParam(ListadoParametros.PAGE).orElse(ListadoParametros.PAGE_POR_DEFECTO),
                request.queryParam(ListadoParametros.SIZE).orElse(ListadoParametros.SIZE_POR_DEFECTO),
                request.queryParam(ListadoParametros.SORT_BY).orElse(ListadoParametros.SORT_BY_POR_DEFECTO),
                request.queryParam(ListadoParametros.DIRECTION).orElse(ListadoParametros.DIRECTION_POR_DEFECTO));
    }

    private Mono<ServerResponse> crearRespuestaCreada(CapacidadResponse capacidad) {
        return ServerResponse.status(HttpStatus.CREATED)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(capacidad);
    }

    private static Mono<ServerResponse> crearRespuestaOk(Object cuerpo) {
        return ServerResponse.ok()
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(cuerpo);
    }
}
