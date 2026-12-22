package com.onclass.capacidad.application.config;

import com.onclass.capacidad.domain.api.CapacidadServicePort;
import com.onclass.capacidad.domain.spi.CapacidadPersistencePort;
import com.onclass.capacidad.domain.spi.TecnologiaClientPort;
import com.onclass.capacidad.domain.spi.TransaccionPort;
import com.onclass.capacidad.domain.usecase.CapacidadUseCase;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class UseCasesConfig {

    @Bean
    public CapacidadServicePort capacidadServicePort(CapacidadPersistencePort capacidadPersistencePort,
                                                     TecnologiaClientPort tecnologiaClientPort,
                                                     TransaccionPort transaccionPort) {
        return new CapacidadUseCase(capacidadPersistencePort, tecnologiaClientPort, transaccionPort);
    }
}
