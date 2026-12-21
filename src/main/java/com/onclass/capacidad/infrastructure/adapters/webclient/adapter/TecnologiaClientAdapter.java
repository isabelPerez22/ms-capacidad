package com.onclass.capacidad.infrastructure.adapters.webclient.adapter;

import com.onclass.capacidad.domain.spi.TecnologiaClientPort;
import org.springframework.stereotype.Component;

@Component
public class TecnologiaClientAdapter implements TecnologiaClientPort {

    // TODO: al implementar las llamadas con WebClient, traducir los errores así:
    //  - 404 -> BusinessException(TECNOLOGIA_NOT_FOUND)
    //  - 5xx, timeout y conexión rechazada -> TechnicalException(TECNOLOGIA_SERVICE_ERROR)
}
