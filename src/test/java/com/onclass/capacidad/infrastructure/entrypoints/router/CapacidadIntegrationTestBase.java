package com.onclass.capacidad.infrastructure.entrypoints.router;

import com.onclass.capacidad.TestcontainersConfiguration;
import com.onclass.capacidad.domain.enums.TechnicalMessage;
import com.onclass.capacidad.infrastructure.adapters.persistence.entity.CapacidadEntity;
import com.onclass.capacidad.infrastructure.adapters.persistence.entity.CapacidadTecnologiaEntity;
import mockwebserver3.MockResponse;
import mockwebserver3.MockWebServer;
import mockwebserver3.RecordedRequest;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Import;
import org.springframework.data.r2dbc.core.R2dbcEntityTemplate;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.reactive.server.WebTestClient;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** Contexto completo con MySQL en Testcontainers y ms-tecnologia simulado, con las tablas limpias en cada test. */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
abstract class CapacidadIntegrationTestBase {

    protected static final String DESCRIPCION = "Descripción";

    private static MockWebServer servidorTecnologias;

    @Autowired
    protected R2dbcEntityTemplate entityTemplate;

    protected WebTestClient webTestClient;

    @Autowired
    private ApplicationContext applicationContext;

    private int peticionesPrevias;

    // Sin cierre explícito: el contexto de Spring queda en caché apuntando a este servidor
    @DynamicPropertySource
    static void configurarServicioDeTecnologias(DynamicPropertyRegistry registry) throws IOException {
        servidorTecnologias = new MockWebServer();
        servidorTecnologias.start();
        registry.add("services.tecnologia.url",
                () -> "http://" + servidorTecnologias.getHostName() + ":" + servidorTecnologias.getPort());
    }

    @BeforeEach
    void prepararEscenario() throws InterruptedException {
        webTestClient = WebTestClient.bindToApplicationContext(applicationContext).build();
        peticionesPrevias = servidorTecnologias.getRequestCount();
        descartarPeticionesPrevias();
        StepVerifier.create(entityTemplate.delete(CapacidadTecnologiaEntity.class).all()
                        .then(entityTemplate.delete(CapacidadEntity.class).all()))
                .expectNextCount(1)
                .verifyComplete();
    }

    protected Long crearCapacidad(String nombre, Long... tecnologiaIds) {
        List<Long> idGenerado = new ArrayList<>();
        StepVerifier.create(entityTemplate.insert(new CapacidadEntity(null, nombre, DESCRIPCION))
                        .flatMap(capacidad -> Flux.fromArray(tecnologiaIds)
                                .concatMap(tecnologiaId -> entityTemplate.insert(
                                        new CapacidadTecnologiaEntity(capacidad.id(), tecnologiaId)))
                                .then(Mono.just(capacidad.id()))))
                .consumeNextWith(idGenerado::add)
                .verifyComplete();
        return idGenerado.get(0);
    }

    protected static void simularTecnologiasExistentes(Long... ids) {
        String cuerpo = Stream.of(ids)
                .map(id -> "{\"id\": %d, \"nombre\": \"%s\"}".formatted(id, nombreTecnologia(id)))
                .collect(Collectors.joining(",", "[", "]"));
        servidorTecnologias.enqueue(new MockResponse.Builder()
                .code(200)
                .addHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                .body(cuerpo)
                .build());
    }

    protected static void simularServicioDeTecnologiasCaido() {
        servidorTecnologias.enqueue(new MockResponse.Builder().code(500).build());
    }

    protected static void simularTecnologiasEliminadas() {
        servidorTecnologias.enqueue(new MockResponse.Builder().code(204).build());
    }

    protected static void simularEliminacionDeTecnologiasLenta(long segundos) {
        servidorTecnologias.enqueue(new MockResponse.Builder().code(204)
                .headersDelay(segundos, TimeUnit.SECONDS).build());
    }

    protected static RecordedRequest tomarPeticionATecnologias() throws InterruptedException {
        return servidorTecnologias.takeRequest(1, TimeUnit.SECONDS);
    }

    // El servidor se comparte entre clases, así que conserva las peticiones de los tests anteriores
    private static void descartarPeticionesPrevias() throws InterruptedException {
        RecordedRequest peticion;
        do {
            peticion = servidorTecnologias.takeRequest(0, TimeUnit.SECONDS);
        } while (peticion != null);
    }

    protected static String nombreTecnologia(Long id) {
        return "Tecnología " + id;
    }

    protected int contarPeticionesATecnologias() {
        return servidorTecnologias.getRequestCount() - peticionesPrevias;
    }

    protected static void verificarError(WebTestClient.ResponseSpec respuesta, TechnicalMessage esperado) {
        verificarError(respuesta, esperado, esperado.getMessage());
    }

    protected static void verificarError(WebTestClient.ResponseSpec respuesta, TechnicalMessage esperado,
                                         String mensaje) {
        respuesta.expectStatus().isEqualTo(esperado.getHttpStatus())
                .expectBody()
                .jsonPath("$.code").isEqualTo(esperado.getCode())
                .jsonPath("$.message").isEqualTo(mensaje)
                .jsonPath("$.timestamp").exists();
    }
}
