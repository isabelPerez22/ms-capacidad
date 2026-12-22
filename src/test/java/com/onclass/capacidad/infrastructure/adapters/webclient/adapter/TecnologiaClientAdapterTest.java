package com.onclass.capacidad.infrastructure.adapters.webclient.adapter;

import com.onclass.capacidad.domain.enums.TechnicalMessage;
import com.onclass.capacidad.domain.exception.TechnicalException;
import com.onclass.capacidad.infrastructure.adapters.webclient.config.TecnologiaClientProperties;
import mockwebserver3.MockResponse;
import mockwebserver3.MockWebServer;
import mockwebserver3.RecordedRequest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.test.StepVerifier;

import java.io.IOException;
import java.time.Duration;
import java.util.List;
import java.util.Set;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

class TecnologiaClientAdapterTest {

    private static final List<Long> IDS = List.of(1L, 2L, 3L);
    private static final Duration TIMEOUT_HOLGADO = Duration.ofSeconds(10);
    private static final Duration TIMEOUT_CORTO = Duration.ofMillis(200);
    private static final long DEMORA_RESPUESTA_SEGUNDOS = 2;

    private MockWebServer servidor;

    @BeforeEach
    void setUp() throws IOException {
        servidor = new MockWebServer();
        servidor.start();
    }

    @AfterEach
    void tearDown() {
        servidor.close();
    }

    @Test
    void findExistingIds_conRespuesta200_retornaLosIdsRecibidos() {
        // Given
        servidor.enqueue(respuestaJson("""
                [{"id": 1, "nombre": "Java"}, {"id": 3, "nombre": "Python"}]
                """).build());

        // When / Then
        StepVerifier.create(crearAdapter(TIMEOUT_HOLGADO).findExistingIds(IDS))
                .expectNext(Set.of(1L, 3L))
                .verifyComplete();
    }

    @Test
    void findExistingIds_consultaTodosLosIdsEnUnaSolaPeticionGet() throws InterruptedException {
        // Given
        servidor.enqueue(respuestaJson("[]").build());

        // When
        StepVerifier.create(crearAdapter(TIMEOUT_HOLGADO).findExistingIds(IDS))
                .expectNextCount(1)
                .verifyComplete();

        // Then
        RecordedRequest peticion = servidor.takeRequest();
        assertThat(peticion.getMethod()).isEqualTo("GET");
        assertThat(peticion.getUrl().encodedPath()).isEqualTo("/api/tecnologias");
        assertThat(peticion.getUrl().queryParameter("ids")).isEqualTo("1,2,3");
        assertThat(servidor.getRequestCount()).isEqualTo(1);
    }

    @Test
    void findExistingIds_conListaVacia_retornaConjuntoVacio() {
        // Given
        servidor.enqueue(respuestaJson("[]").build());

        // When / Then
        StepVerifier.create(crearAdapter(TIMEOUT_HOLGADO).findExistingIds(IDS))
                .expectNext(Set.of())
                .verifyComplete();
    }

    @ParameterizedTest
    @ValueSource(ints = {400, 404, 500, 503})
    void findExistingIds_conRespuestaDeError_fallaConErrorDelServicio(int status) {
        // Given
        servidor.enqueue(new MockResponse.Builder().code(status).build());

        // When / Then
        verificarErrorDelServicio(crearAdapter(TIMEOUT_HOLGADO));
    }

    @Test
    void findExistingIds_conCuerpoIlegible_fallaConErrorDelServicio() {
        // Given
        servidor.enqueue(respuestaJson("no es json").build());

        // When / Then
        verificarErrorDelServicio(crearAdapter(TIMEOUT_HOLGADO));
    }

    @Test
    void findExistingIds_cuandoLaRespuestaSuperaElTimeout_fallaConErrorDelServicio() {
        // Given
        servidor.enqueue(respuestaJson("[]").headersDelay(DEMORA_RESPUESTA_SEGUNDOS, TimeUnit.SECONDS).build());

        // When / Then
        verificarErrorDelServicio(crearAdapter(TIMEOUT_CORTO));
    }

    @Test
    void findExistingIds_conConexionRechazada_fallaConErrorDelServicio() {
        // Given
        TecnologiaClientAdapter adapter = crearAdapter(TIMEOUT_HOLGADO);
        servidor.close();

        // When / Then
        verificarErrorDelServicio(adapter);
    }

    private TecnologiaClientAdapter crearAdapter(Duration timeout) {
        String url = servidor.url("").toString();
        String urlBase = url.substring(0, url.length() - 1);
        return new TecnologiaClientAdapter(
                WebClient.create(urlBase), new TecnologiaClientProperties(urlBase, timeout));
    }

    private static void verificarErrorDelServicio(TecnologiaClientAdapter adapter) {
        StepVerifier.create(adapter.findExistingIds(IDS))
                .expectErrorSatisfies(error -> {
                    assertThat(error).isInstanceOf(TechnicalException.class);
                    assertThat(((TechnicalException) error).getTechnicalMessage())
                            .isEqualTo(TechnicalMessage.TECNOLOGIA_SERVICE_ERROR);
                })
                .verify();
    }

    private static MockResponse.Builder respuestaJson(String cuerpo) {
        return new MockResponse.Builder()
                .code(200)
                .addHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                .body(cuerpo);
    }
}
