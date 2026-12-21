package com.onclass.capacidad.application.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI capacidadOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("ms-capacidad")
                        .description("Microservicio para la gestión de capacidades y su asociación con tecnologías.")
                        .version("1.0.0"));
    }
}
