package com.onclass.capacidad.infrastructure.entrypoints.router;

import com.onclass.capacidad.domain.enums.TechnicalMessage;
import com.onclass.capacidad.infrastructure.adapters.persistence.entity.CapacidadEntity;
import com.onclass.capacidad.infrastructure.adapters.persistence.entity.CapacidadTecnologiaEntity;
import com.onclass.capacidad.infrastructure.entrypoints.dto.CapacidadRequest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.reactive.server.WebTestClient;
import reactor.test.StepVerifier;

import java.util.List;

import static com.onclass.capacidad.infrastructure.entrypoints.router.CapacidadRouter.CAPACIDADES_PATH;
import static org.assertj.core.api.Assertions.assertThat;

class CapacidadRouterIntegrationTest extends CapacidadIntegrationTestBase {

    private static final String NOMBRE = "Backend Java";
    private static final String DESCRIPCION = "Desarrollo de servicios reactivos";

    @Test
    void registrarCapacidad_conDatosValidos_responde201ConElRecurso() {
        // Given
        simularTecnologiasExistentes(1L, 2L, 3L);

        // When / Then
        registrar(List.of(1L, 2L, 3L))
                .expectStatus().isCreated()
                .expectBody()
                .jsonPath("$.id").isNumber()
                .jsonPath("$.nombre").isEqualTo(NOMBRE)
                .jsonPath("$.descripcion").isEqualTo(DESCRIPCION)
                .jsonPath("$.tecnologiaIds").isEqualTo(List.of(1, 2, 3));
    }

    @Test
    void registrarCapacidad_conDatosValidos_persisteLaCapacidadYSusAsociaciones() {
        // Given
        simularTecnologiasExistentes(1L, 2L, 3L);

        // When
        registrar(List.of(1L, 2L, 3L)).expectStatus().isCreated();

        // Then
        StepVerifier.create(entityTemplate.select(CapacidadEntity.class).one().zipWith(
                        entityTemplate.select(CapacidadTecnologiaEntity.class).all().collectList()))
                .assertNext(guardado -> {
                    Long id = guardado.getT1().id();
                    assertThat(guardado.getT1()).isEqualTo(new CapacidadEntity(id, NOMBRE, DESCRIPCION));
                    assertThat(guardado.getT2()).containsExactlyInAnyOrder(
                            new CapacidadTecnologiaEntity(id, 1L),
                            new CapacidadTecnologiaEntity(id, 2L),
                            new CapacidadTecnologiaEntity(id, 3L));
                })
                .verifyComplete();
    }

    @Test
    void registrarCapacidad_conTecnologiasRepetidas_responde400SinConsultarElServicioNiGuardar() {
        // When / Then
        verificarError(registrar(List.of(1L, 1L, 2L)), TechnicalMessage.TECNOLOGIAS_DUPLICADAS);
        assertThat(contarPeticionesATecnologias()).isZero();
        verificarQueNoHayDatosGuardados();
    }

    @Test
    void registrarCapacidad_conJsonMalformado_responde400ConSolicitudInvalida() {
        verificarError(registrarCuerpo("{ \"nombre\": "), TechnicalMessage.INVALID_REQUEST);
    }

    @Test
    void registrarCapacidad_sinCuerpo_responde400ConSolicitudInvalida() {
        verificarError(registrarCuerpo(""), TechnicalMessage.INVALID_REQUEST);
    }

    @Test
    void registrarCapacidad_conTecnologiasInexistentes_responde404IndicandoCualesYNoGuarda() {
        // Given
        simularTecnologiasExistentes(1L, 2L);

        // When / Then
        verificarError(registrar(List.of(1L, 2L, 98L, 99L)), TechnicalMessage.TECNOLOGIA_NOT_FOUND,
                TechnicalMessage.TECNOLOGIA_NOT_FOUND.getMessage() + ": 98, 99");
        verificarQueNoHayDatosGuardados();
    }

    @Test
    void registrarCapacidad_conServicioDeTecnologiasCaido_responde503YNoGuarda() {
        // Given
        simularServicioDeTecnologiasCaido();

        // When / Then
        verificarError(registrar(List.of(1L, 2L, 3L)), TechnicalMessage.TECNOLOGIA_SERVICE_ERROR);
        verificarQueNoHayDatosGuardados();
    }

    @Test
    void apiDocs_documentaElRegistroConTodasSusRespuestas() {
        webTestClient.get().uri("/v3/api-docs")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.paths['" + CAPACIDADES_PATH + "'].post.responses.keys()")
                .value(respuestas -> assertThat(respuestas.toString()).contains("201", "400", "404", "500", "503"));
    }

    /** Una restricción temporal en MySQL rechaza la última asociación, después de insertar todo lo anterior. */
    @Nested
    class CuandoFallaElGuardadoDeUnaAsociacion {

        private static final long ID_RECHAZADO = 999L;

        @BeforeEach
        void agregarRestriccion() {
            ejecutarSql("ALTER TABLE capacidad_tecnologia ADD CONSTRAINT ck_rechazo_test CHECK (tecnologia_id <> "
                    + ID_RECHAZADO + ")");
        }

        @AfterEach
        void quitarRestriccion() {
            ejecutarSql("ALTER TABLE capacidad_tecnologia DROP CHECK ck_rechazo_test");
        }

        @Test
        void registrarCapacidad_revierteLaCapacidadYLasAsociacionesYaInsertadas() {
            // Given
            simularTecnologiasExistentes(1L, 2L, ID_RECHAZADO);

            // When / Then
            verificarError(registrar(List.of(1L, 2L, ID_RECHAZADO)), TechnicalMessage.INTERNAL_ERROR);
            verificarQueNoHayDatosGuardados();
        }

        private void ejecutarSql(String sql) {
            StepVerifier.create(entityTemplate.getDatabaseClient().sql(sql).then()).verifyComplete();
        }
    }

    private WebTestClient.ResponseSpec registrar(List<Long> tecnologiaIds) {
        return webTestClient.post().uri(CAPACIDADES_PATH)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(new CapacidadRequest(NOMBRE, DESCRIPCION, tecnologiaIds))
                .exchange();
    }

    private WebTestClient.ResponseSpec registrarCuerpo(String cuerpo) {
        return webTestClient.post().uri(CAPACIDADES_PATH)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(cuerpo)
                .exchange();
    }

    private void verificarQueNoHayDatosGuardados() {
        StepVerifier.create(entityTemplate.select(CapacidadEntity.class).all())
                .verifyComplete();
        StepVerifier.create(entityTemplate.select(CapacidadTecnologiaEntity.class).all())
                .verifyComplete();
    }
}
