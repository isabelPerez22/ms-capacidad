package com.onclass.capacidad.infrastructure.adapters.webclient.adapter;

import com.onclass.capacidad.domain.enums.TechnicalMessage;
import com.onclass.capacidad.domain.exception.TechnicalException;
import com.onclass.capacidad.domain.model.Tecnologia;
import com.onclass.capacidad.infrastructure.adapters.webclient.config.TecnologiaClientProperties;
import com.onclass.capacidad.infrastructure.adapters.webclient.mapper.TecnologiaClientMapper;
import mockwebserver3.MockResponse;
import mockwebserver3.MockWebServer;
import mockwebserver3.RecordedRequest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.io.IOException;
import java.time.Duration;
import java.util.List;
import java.util.Set;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

@ExtendWith(OutputCaptureExtension.class)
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
        verificarErrorDelServicio(crearAdapter(TIMEOUT_HOLGADO).findExistingIds(IDS));
    }

    @Test
    void findExistingIds_conCuerpoIlegible_fallaConErrorDelServicio() {
        // Given
        servidor.enqueue(respuestaJson("no es json").build());

        // When / Then
        verificarErrorDelServicio(crearAdapter(TIMEOUT_HOLGADO).findExistingIds(IDS));
    }

    @Test
    void findExistingIds_cuandoLaRespuestaSuperaElTimeout_fallaConErrorDelServicio() {
        // Given
        servidor.enqueue(respuestaJson("[]").headersDelay(DEMORA_RESPUESTA_SEGUNDOS, TimeUnit.SECONDS).build());

        // When / Then
        verificarErrorDelServicio(crearAdapter(TIMEOUT_CORTO).findExistingIds(IDS));
    }

    @Test
    void findExistingIds_conConexionRechazada_fallaConErrorDelServicio() {
        // Given
        TecnologiaClientAdapter adapter = crearAdapter(TIMEOUT_HOLGADO);
        servidor.close();

        // When / Then
        verificarErrorDelServicio(adapter.findExistingIds(IDS));
    }

    @Test
    void findAllByIds_conRespuesta200_retornaIdYNombreDeCadaTecnologia() {
        // Given
        servidor.enqueue(respuestaJson("""
                [{"id": 1, "nombre": "Java"}, {"id": 2, "nombre": "Spring"}, {"id": 3, "nombre": "MySQL"}]
                """).build());

        // When / Then
        StepVerifier.create(crearAdapter(TIMEOUT_HOLGADO).findAllByIds(IDS))
                .expectNext(List.of(
                        new Tecnologia(1L, "Java"), new Tecnologia(2L, "Spring"), new Tecnologia(3L, "MySQL")))
                .verifyComplete();
    }

    @Test
    void findAllByIds_cuandoFaltanTecnologias_retornaLasEncontradasYLoAvisaEnElLog(CapturedOutput output) {
        // Given
        servidor.enqueue(respuestaJson("""
                [{"id": 1, "nombre": "Java"}]
                """).build());

        // When / Then
        StepVerifier.create(crearAdapter(TIMEOUT_HOLGADO).findAllByIds(IDS))
                .expectNext(List.of(new Tecnologia(1L, "Java")))
                .verifyComplete();
        assertThat(output).contains("ms-tecnologia no devolvió 2 de las tecnologías asociadas");
    }

    @Test
    void findAllByIds_conRespuesta500_fallaConErrorDelServicio() {
        // Given
        servidor.enqueue(new MockResponse.Builder().code(500).build());

        // When / Then
        verificarErrorDelServicio(crearAdapter(TIMEOUT_HOLGADO).findAllByIds(IDS));
    }

    @Test
    void deleteAllByIds_enviaTodosLosIdsEnUnaSolaPeticionDelete() throws InterruptedException {
        // Given
        servidor.enqueue(new MockResponse.Builder().code(204).build());

        // When
        StepVerifier.create(crearAdapter(TIMEOUT_HOLGADO).deleteAllByIds(IDS)).verifyComplete();

        // Then
        RecordedRequest peticion = servidor.takeRequest();
        assertThat(peticion.getMethod()).isEqualTo("DELETE");
        assertThat(peticion.getUrl().encodedPath()).isEqualTo("/api/tecnologias");
        assertThat(peticion.getUrl().queryParameter("ids")).isEqualTo("1,2,3");
        assertThat(servidor.getRequestCount()).isEqualTo(1);
    }

    @ParameterizedTest
    @ValueSource(ints = {400, 500, 503})
    void deleteAllByIds_conRespuestaDeError_fallaSinReintentar(int status) {
        // Given
        servidor.enqueue(new MockResponse.Builder().code(status).build());

        // When / Then
        verificarErrorDelServicio(crearAdapter(TIMEOUT_HOLGADO).deleteAllByIds(IDS));
        assertThat(servidor.getRequestCount()).isEqualTo(1);
    }

    @Test
    void deleteAllByIds_cuandoSuperaElTimeoutDeEliminacion_fallaConErrorDelServicio() {
        // Given
        servidor.enqueue(new MockResponse.Builder().code(204)
                .headersDelay(DEMORA_RESPUESTA_SEGUNDOS, TimeUnit.SECONDS).build());

        // When / Then
        verificarErrorDelServicio(crearAdapter(TIMEOUT_HOLGADO, TIMEOUT_CORTO).deleteAllByIds(IDS));
    }

    private TecnologiaClientAdapter crearAdapter(Duration timeout) {
        return crearAdapter(timeout, timeout);
    }

    private TecnologiaClientAdapter crearAdapter(Duration timeout, Duration timeoutEliminacion) {
        String url = servidor.url("").toString();
        String urlBase = url.substring(0, url.length() - 1);
        return new TecnologiaClientAdapter(
                WebClient.create(urlBase), new TecnologiaClientProperties(urlBase, timeout, timeoutEliminacion),
                new TecnologiaClientMapper());
    }

    private static void verificarErrorDelServicio(Mono<?> resultado) {
        StepVerifier.create(resultado)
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
