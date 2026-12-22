package com.onclass.capacidad.application.config;

import com.onclass.capacidad.infrastructure.adapters.webclient.config.TecnologiaClientProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.reactive.function.client.WebClient;

@Configuration
@EnableConfigurationProperties(TecnologiaClientProperties.class)
public class WebClientConfig {

    @Bean
    public WebClient tecnologiaWebClient(WebClient.Builder webClientBuilder, TecnologiaClientProperties properties) {
        return webClientBuilder.baseUrl(properties.url()).build();
    }
}
