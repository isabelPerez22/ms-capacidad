package com.onclass.capacidad.infrastructure.entrypoints.router;

import com.onclass.capacidad.domain.enums.TechnicalMessage;
import com.onclass.capacidad.infrastructure.adapters.persistence.entity.CapacidadEntity;
import com.onclass.capacidad.infrastructure.adapters.persistence.entity.CapacidadTecnologiaEntity;
import mockwebserver3.RecordedRequest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.test.web.reactive.server.WebTestClient;
import reactor.test.StepVerifier;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import static com.onclass.capacidad.infrastructure.entrypoints.router.CapacidadRouter.CAPACIDADES_PATH;
import static org.assertj.core.api.Assertions.assertThat;

class EliminarCapacidadesPorIdsIntegrationTest extends CapacidadIntegrationTestBase {

    private static final long ID_INEXISTENTE = Long.MAX_VALUE;
    // Mayor que los 2 s configurados y menor que los 5 s que espera WebTestClient
    private static final long DEMORA_SOBRE_EL_TIMEOUT_SEGUNDOS = 4;

    @Test
    void eliminarCapacidades_conTecnologiasExclusivas_lasEliminaEnMsTecnologia() throws InterruptedException {
        // Given
        Long id = crearCapacidad("Backend", 1L, 2L, 3L);
        simularTecnologiasEliminadas();

        // When
        eliminarConExito(String.valueOf(id));

        // Then
        verificarTecnologiasEliminadas("1,2,3");
        assertThat(buscarCapacidadIds()).isEmpty();
        assertThat(buscarAsociaciones()).isEmpty();
    }

    @Test
    void eliminarCapacidades_conTecnologiaCompartidaConOtraCapacidad_laConserva() throws InterruptedException {
        // Given
        Long id = crearCapacidad("Backend", 1L, 2L, 3L);
        Long idConservada = crearCapacidad("Datos", 3L, 4L, 5L);
        simularTecnologiasEliminadas();

        // When
        eliminarConExito(String.valueOf(id));

        // Then
        verificarTecnologiasEliminadas("1,2");
        assertThat(buscarCapacidadIds()).containsExactly(idConservada);
        assertThat(buscarAsociaciones()).containsExactlyInAnyOrder(asociaciones(idConservada, 3L, 4L, 5L));
    }

    @Test
    void eliminarCapacidades_conTecnologiaCompartidaSoloEntreLasBorradas_laElimina() throws InterruptedException {
        // Given
        Long idBackend = crearCapacidad("Backend", 1L, 2L, 3L);
        Long idDatos = crearCapacidad("Datos", 3L, 4L, 5L);
        Long idConservada = crearCapacidad("Web", 5L, 6L, 7L);
        simularTecnologiasEliminadas();

        // When
        eliminarConExito(idBackend + "," + idDatos);

        // Then
        verificarTecnologiasEliminadas("1,2,3,4");
        assertThat(buscarCapacidadIds()).containsExactly(idConservada);
    }

    @Test
    void eliminarCapacidades_sinHuerfanas_noLlamaAMsTecnologia() {
        // Given
        Long id = crearCapacidad("Backend", 1L, 2L, 3L);
        Long idConservada = crearCapacidad("Fullstack", 1L, 2L, 3L);

        // When
        eliminarConExito(String.valueOf(id));

        // Then
        assertThat(contarPeticionesATecnologias()).isZero();
        assertThat(buscarCapacidadIds()).containsExactly(idConservada);
    }

    @Test
    void eliminarCapacidades_cuandoMsTecnologiaResponde500_responde503YRevierteTodo() {
        // Given
        Long id = crearCapacidad("Backend", 1L, 2L, 3L);
        simularServicioDeTecnologiasCaido();

        // When / Then
        verificarErrorConRollback(id);
    }

    @Test
    void eliminarCapacidades_cuandoMsTecnologiaSuperaElTimeout_responde503YRevierteTodo() {
        // Given
        Long id = crearCapacidad("Backend", 1L, 2L, 3L);
        simularEliminacionDeTecnologiasLenta(DEMORA_SOBRE_EL_TIMEOUT_SEGUNDOS);

        // When / Then
        verificarErrorConRollback(id);
    }

    @Test
    void eliminarCapacidades_alRepetirLaPeticion_responde204SinVolverALlamarAMsTecnologia() {
        // Given
        Long id = crearCapacidad("Backend", 1L, 2L, 3L);
        simularTecnologiasEliminadas();

        // When
        eliminarConExito(String.valueOf(id));
        eliminarConExito(String.valueOf(id));

        // Then
        assertThat(contarPeticionesATecnologias()).isEqualTo(1);
    }

    @Test
    void eliminarCapacidades_conAlgunIdInexistente_eliminaLasQueExisten() {
        // Given
        Long id = crearCapacidad("Backend", 1L, 2L, 3L);
        simularTecnologiasEliminadas();

        // When
        eliminarConExito(id + "," + ID_INEXISTENTE);

        // Then
        assertThat(buscarCapacidadIds()).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "?ids=", "?ids=abc", "?ids=1,abc", "?ids=1,", "?ids=1.5"})
    void eliminarCapacidades_conIdsInvalidos_responde400(String parametros) {
        verificarError(eliminar(parametros), TechnicalMessage.INVALID_IDS);
    }

    @Test
    void apiDocs_documentaLaEliminacionConTodasSusRespuestas() {
        webTestClient.get().uri("/v3/api-docs")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.paths['" + CAPACIDADES_PATH + "'].delete.responses.keys()")
                .value(respuestas -> assertThat(respuestas.toString()).contains("204", "400", "500", "503"));
    }

    private void verificarErrorConRollback(Long id) {
        verificarError(eliminar("?ids=" + id), TechnicalMessage.TECNOLOGIA_SERVICE_ERROR);
        assertThat(contarPeticionesATecnologias()).isEqualTo(1);
        assertThat(buscarCapacidadIds()).containsExactly(id);
        assertThat(buscarAsociaciones()).containsExactlyInAnyOrder(asociaciones(id, 1L, 2L, 3L));
    }

    private void verificarTecnologiasEliminadas(String ids) throws InterruptedException {
        RecordedRequest peticion = tomarPeticionATecnologias();
        assertThat(peticion).isNotNull();
        assertThat(peticion.getMethod()).isEqualTo("DELETE");
        assertThat(peticion.getUrl().encodedPath()).isEqualTo("/api/tecnologias");
        assertThat(peticion.getUrl().queryParameter("ids")).isEqualTo(ids);
        assertThat(contarPeticionesATecnologias()).isEqualTo(1);
    }

    private WebTestClient.ResponseSpec eliminar(String parametros) {
        return webTestClient.delete().uri(CAPACIDADES_PATH + parametros).exchange();
    }

    private void eliminarConExito(String ids) {
        eliminar("?ids=" + ids)
                .expectStatus().isNoContent()
                .expectBody().isEmpty();
    }

    private List<Long> buscarCapacidadIds() {
        return buscarTodos(CapacidadEntity.class).stream().map(CapacidadEntity::id).toList();
    }

    private List<CapacidadTecnologiaEntity> buscarAsociaciones() {
        return buscarTodos(CapacidadTecnologiaEntity.class);
    }

    private <T> List<T> buscarTodos(Class<T> tipo) {
        List<T> filas = new ArrayList<>();
        StepVerifier.create(entityTemplate.select(tipo).all().collectList())
                .consumeNextWith(filas::addAll)
                .verifyComplete();
        return filas;
    }

    private static CapacidadTecnologiaEntity[] asociaciones(Long capacidadId, Long... tecnologiaIds) {
        return Stream.of(tecnologiaIds)
                .map(tecnologiaId -> new CapacidadTecnologiaEntity(capacidadId, tecnologiaId))
                .toArray(CapacidadTecnologiaEntity[]::new);
    }
}
