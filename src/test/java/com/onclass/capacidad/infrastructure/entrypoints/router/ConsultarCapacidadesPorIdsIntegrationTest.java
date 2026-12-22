package com.onclass.capacidad.infrastructure.entrypoints.router;

import com.onclass.capacidad.domain.enums.TechnicalMessage;
import com.onclass.capacidad.infrastructure.entrypoints.dto.CapacidadResumenResponse;
import com.onclass.capacidad.infrastructure.entrypoints.dto.TecnologiaResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.test.web.reactive.server.WebTestClient;

import java.util.List;
import java.util.stream.Stream;

import static com.onclass.capacidad.infrastructure.entrypoints.router.CapacidadRouter.CAPACIDADES_DETALLE_PATH;
import static org.assertj.core.api.Assertions.assertThat;

class ConsultarCapacidadesPorIdsIntegrationTest extends CapacidadIntegrationTestBase {

    private static final long ID_INEXISTENTE = Long.MAX_VALUE;

    @Test
    void consultarCapacidadesPorIds_conIdsExistentes_responde200SoloConLasSolicitadas() {
        // Given
        Long idBackend = crearCapacidad("Backend", 1L, 2L, 3L);
        Long idDatos = crearCapacidad("Datos", 2L, 3L, 4L);
        crearCapacidad("No solicitada", 1L, 2L, 3L);
        simularTecnologiasExistentes(1L, 2L, 3L, 4L);

        // When / Then
        assertThat(consultarConExito(idBackend + "," + idDatos)).containsExactlyInAnyOrder(
                new CapacidadResumenResponse(idBackend, "Backend", tecnologias(1L, 2L, 3L)),
                new CapacidadResumenResponse(idDatos, "Datos", tecnologias(2L, 3L, 4L)));
    }

    @Test
    void consultarCapacidadesPorIds_respondeSoloIdNombreYTecnologias() {
        // Given
        Long id = crearCapacidad("Backend", 1L, 2L, 3L);
        simularTecnologiasExistentes(1L, 2L, 3L);

        // When / Then
        consultar("?ids=" + id)
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$[0].id").isEqualTo(id)
                .jsonPath("$[0].nombre").isEqualTo("Backend")
                .jsonPath("$[0].tecnologias.length()").isEqualTo(3)
                .jsonPath("$[0].descripcion").doesNotExist();
    }

    @Test
    void consultarCapacidadesPorIds_conVariasCapacidades_consultaTecnologiasUnaSolaVez() {
        // Given
        Long idBackend = crearCapacidad("Backend", 1L, 2L, 3L);
        Long idDatos = crearCapacidad("Datos", 2L, 3L, 4L);
        simularTecnologiasExistentes(1L, 2L, 3L, 4L);

        // When
        consultarConExito(idBackend + "," + idDatos);

        // Then
        assertThat(contarPeticionesATecnologias()).isEqualTo(1);
    }

    @Test
    void consultarCapacidadesPorIds_conAlgunIdInexistente_loOmiteDeLaRespuesta() {
        // Given
        Long id = crearCapacidad("Backend", 1L, 2L, 3L);
        simularTecnologiasExistentes(1L, 2L, 3L);

        // When / Then
        assertThat(consultarConExito(id + "," + ID_INEXISTENTE))
                .extracting(CapacidadResumenResponse::id)
                .containsExactly(id);
    }

    @Test
    void consultarCapacidadesPorIds_conIdRepetido_retornaLaCapacidadUnaSolaVez() {
        // Given
        Long id = crearCapacidad("Backend", 1L, 2L, 3L);
        simularTecnologiasExistentes(1L, 2L, 3L);

        // When / Then
        assertThat(consultarConExito(id + "," + id)).hasSize(1);
    }

    @Test
    void consultarCapacidadesPorIds_sinCoincidencias_responde200ConListaVaciaSinConsultarTecnologias() {
        // When / Then
        assertThat(consultarConExito(String.valueOf(ID_INEXISTENTE))).isEmpty();
        assertThat(contarPeticionesATecnologias()).isZero();
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "?ids=", "?ids=abc", "?ids=1,abc", "?ids=1,", "?ids=1.5"})
    void consultarCapacidadesPorIds_conIdsAusentesVaciosONoNumericos_responde400(String parametros) {
        verificarError(consultar(parametros), TechnicalMessage.INVALID_IDS);
    }

    @Test
    void consultarCapacidadesPorIds_conServicioDeTecnologiasCaido_responde503() {
        // Given
        Long id = crearCapacidad("Backend", 1L, 2L, 3L);
        simularServicioDeTecnologiasCaido();

        // When / Then
        verificarError(consultar("?ids=" + id), TechnicalMessage.TECNOLOGIA_SERVICE_ERROR);
    }

    @Test
    void apiDocs_documentaLaConsultaPorIdsConTodasSusRespuestas() {
        webTestClient.get().uri("/v3/api-docs")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.paths['" + CAPACIDADES_DETALLE_PATH + "'].get.responses.keys()")
                .value(respuestas -> assertThat(respuestas.toString()).contains("200", "400", "500", "503"));
    }

    private WebTestClient.ResponseSpec consultar(String parametros) {
        return webTestClient.get().uri(CAPACIDADES_DETALLE_PATH + parametros).exchange();
    }

    private List<CapacidadResumenResponse> consultarConExito(String ids) {
        return consultar("?ids=" + ids)
                .expectStatus().isOk()
                .expectBodyList(CapacidadResumenResponse.class)
                .returnResult()
                .getResponseBody();
    }

    private static List<TecnologiaResponse> tecnologias(Long... ids) {
        return Stream.of(ids).map(id -> new TecnologiaResponse(id, nombreTecnologia(id))).toList();
    }
}
