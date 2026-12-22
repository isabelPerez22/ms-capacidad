package com.onclass.capacidad.infrastructure.entrypoints.handler;

import com.onclass.capacidad.domain.api.CapacidadServicePort;
import com.onclass.capacidad.domain.enums.TechnicalMessage;
import com.onclass.capacidad.domain.exception.BusinessException;
import com.onclass.capacidad.infrastructure.entrypoints.dto.CapacidadRequest;
import com.onclass.capacidad.infrastructure.entrypoints.dto.CapacidadResponse;
import com.onclass.capacidad.infrastructure.entrypoints.mapper.CapacidadDtoMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.server.ServerRequest;
import org.springframework.web.reactive.function.server.ServerResponse;
import reactor.core.publisher.Mono;

@Slf4j
@Component
@RequiredArgsConstructor
public class CapacidadHandler {

    private final CapacidadServicePort capacidadServicePort;
    private final CapacidadDtoMapper capacidadDtoMapper;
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

    private Mono<ServerResponse> crearRespuestaCreada(CapacidadResponse capacidad) {
        return ServerResponse.status(HttpStatus.CREATED)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(capacidad);
    }
}
