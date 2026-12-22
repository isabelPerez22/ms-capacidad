package com.onclass.capacidad.infrastructure.adapters.webclient.adapter;

import com.onclass.capacidad.domain.enums.TechnicalMessage;
import com.onclass.capacidad.domain.exception.TechnicalException;
import com.onclass.capacidad.domain.model.Tecnologia;
import com.onclass.capacidad.domain.spi.TecnologiaClientPort;
import com.onclass.capacidad.infrastructure.adapters.webclient.config.TecnologiaClientProperties;
import com.onclass.capacidad.infrastructure.adapters.webclient.dto.TecnologiaClientResponse;
import com.onclass.capacidad.infrastructure.adapters.webclient.mapper.TecnologiaClientMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.util.UriBuilder;
import reactor.core.publisher.Mono;

import java.net.URI;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@Component
@RequiredArgsConstructor
public class TecnologiaClientAdapter implements TecnologiaClientPort {

    private static final String TECNOLOGIAS_PATH = "/api/tecnologias";
    private static final String PARAMETRO_IDS = "ids";
    private static final String SEPARADOR_IDS = ",";

    private final WebClient tecnologiaWebClient;
    private final TecnologiaClientProperties properties;
    private final TecnologiaClientMapper tecnologiaClientMapper;

    @Override
    public Mono<Set<Long>> findExistingIds(List<Long> ids) {
        return consultarTecnologias(ids)
                .map(tecnologias -> tecnologias.stream().map(Tecnologia::id).collect(Collectors.toSet()));
    }

    @Override
    public Mono<List<Tecnologia>> findAllByIds(List<Long> ids) {
        return consultarTecnologias(ids)
                .doOnNext(tecnologias -> avisarSiFaltan(ids.size() - tecnologias.size()));
    }

    @Override
    public Mono<Void> deleteAllByIds(List<Long> ids) {
        return tecnologiaWebClient.delete()
                .uri(uriBuilder -> crearUri(uriBuilder, ids))
                .retrieve()
                .toBodilessEntity()
                .timeout(properties.timeoutEliminacion())
                .onErrorMap(this::aServicioNoDisponible)
                .then();
    }

    private Mono<List<Tecnologia>> consultarTecnologias(List<Long> ids) {
        return tecnologiaWebClient.get()
                .uri(uriBuilder -> crearUri(uriBuilder, ids))
                .retrieve()
                .bodyToFlux(TecnologiaClientResponse.class)
                .map(tecnologiaClientMapper::toModel)
                .collectList()
                .timeout(properties.timeout())
                .onErrorMap(this::aServicioNoDisponible);
    }

    private static URI crearUri(UriBuilder uriBuilder, List<Long> ids) {
        return uriBuilder.path(TECNOLOGIAS_PATH)
                .queryParam(PARAMETRO_IDS, unirIds(ids))
                .build();
    }

    private static String unirIds(List<Long> ids) {
        return ids.stream()
                .map(String::valueOf)
                .collect(Collectors.joining(SEPARADOR_IDS));
    }

    private static void avisarSiFaltan(int faltantes) {
        if (faltantes > 0) {
            log.warn("ms-tecnologia no devolvió {} de las tecnologías asociadas; se omiten del listado", faltantes);
        }
    }

    private TechnicalException aServicioNoDisponible(Throwable error) {
        log.error("Falló la llamada a ms-tecnologia", error);
        return new TechnicalException(TechnicalMessage.TECNOLOGIA_SERVICE_ERROR);
    }
}
