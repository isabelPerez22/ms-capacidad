package com.onclass.capacidad.infrastructure.adapters.webclient.adapter;

import com.onclass.capacidad.domain.enums.TechnicalMessage;
import com.onclass.capacidad.domain.exception.TechnicalException;
import com.onclass.capacidad.domain.spi.TecnologiaClientPort;
import com.onclass.capacidad.infrastructure.adapters.webclient.config.TecnologiaClientProperties;
import com.onclass.capacidad.infrastructure.adapters.webclient.dto.TecnologiaClientResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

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

    @Override
    public Mono<Set<Long>> findExistingIds(List<Long> ids) {
        return tecnologiaWebClient.get()
                .uri(uriBuilder -> uriBuilder.path(TECNOLOGIAS_PATH)
                        .queryParam(PARAMETRO_IDS, unirIds(ids))
                        .build())
                .retrieve()
                .bodyToFlux(TecnologiaClientResponse.class)
                .map(TecnologiaClientResponse::id)
                .collect(Collectors.toSet())
                .timeout(properties.timeout())
                .onErrorMap(this::aServicioNoDisponible);
    }

    private static String unirIds(List<Long> ids) {
        return ids.stream()
                .map(String::valueOf)
                .collect(Collectors.joining(SEPARADOR_IDS));
    }

    private TechnicalException aServicioNoDisponible(Throwable error) {
        log.error("Falló la consulta de tecnologías a ms-tecnologia", error);
        return new TechnicalException(TechnicalMessage.TECNOLOGIA_SERVICE_ERROR);
    }
}
