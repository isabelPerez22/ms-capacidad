package com.onclass.capacidad.infrastructure.adapters.webclient.mapper;

import com.onclass.capacidad.domain.model.Tecnologia;
import com.onclass.capacidad.infrastructure.adapters.webclient.dto.TecnologiaClientResponse;
import org.springframework.stereotype.Component;

@Component
public class TecnologiaClientMapper {

    public Tecnologia toModel(TecnologiaClientResponse response) {
        return new Tecnologia(response.id(), response.nombre());
    }
}
