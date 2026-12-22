package com.onclass.capacidad.infrastructure.entrypoints.router;

import com.onclass.capacidad.domain.enums.TechnicalMessage;
import com.onclass.capacidad.infrastructure.adapters.persistence.entity.CapacidadEntity;
import com.onclass.capacidad.infrastructure.adapters.persistence.entity.CapacidadTecnologiaEntity;
import com.onclass.capacidad.infrastructure.entrypoints.dto.CapacidadDetalleResponse;
import com.onclass.capacidad.infrastructure.entrypoints.dto.CapacidadPaginaResponse;
import com.onclass.capacidad.infrastructure.entrypoints.dto.TecnologiaResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.test.web.reactive.server.WebTestClient;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import static com.onclass.capacidad.infrastructure.entrypoints.router.CapacidadRouter.CAPACIDADES_PATH;
import static org.assertj.core.api.Assertions.assertThat;

class ListarCapacidadesIntegrationTest extends CapacidadIntegrationTestBase {

    private static final String DESCRIPCION = "Descripción";
    private static final Long[] TODAS_LAS_TECNOLOGIAS = {1L, 2L, 3L, 4L, 5L};

    // El orden de creación no coincide con ninguno de los cuatro órdenes posibles
    @ParameterizedTest
    @CsvSource({
            "nombre, asc, Backend Datos Frontend",
            "nombre, desc, Frontend Datos Backend",
            "cantidadTecnologias, asc, Frontend Backend Datos",
            "cantidadTecnologias, desc, Datos Backend Frontend"
    })
    void listarCapacidades_conCadaCombinacionDeOrden_respetaElOrdenPedido(
            String sortBy, String direction, String nombresEsperados) {
        // Given
        crearCapacidad("Backend", 1L, 2L, 3L, 4L);
        crearCapacidad("Frontend", 1L, 2L, 3L);
        crearCapacidad("Datos", 1L, 2L, 3L, 4L, 5L);
        simularTecnologiasExistentes(TODAS_LAS_TECNOLOGIAS);

        // When
        CapacidadPaginaResponse pagina = listarConExito("?sortBy=" + sortBy + "&direction=" + direction);

        // Then
        assertThat(nombres(pagina)).containsExactly(nombresEsperados.split(" "));
    }

    @Test
    void listarCapacidades_sinParametros_usaLosValoresPorDefecto() {
        // Given
        Stream.of("K", "J", "I", "H", "G", "F", "E", "D", "C", "B", "A")
                .forEach(nombre -> crearCapacidad(nombre, 1L, 2L, 3L));
        simularTecnologiasExistentes(TODAS_LAS_TECNOLOGIAS);

        // When
        CapacidadPaginaResponse pagina = listarConExito("");

        // Then
        assertThat(nombres(pagina)).containsExactly("A", "B", "C", "D", "E", "F", "G", "H", "I", "J");
        assertThat(pagina.page()).isZero();
        assertThat(pagina.size()).isEqualTo(10);
    }

    @Test
    void listarCapacidades_segundaPagina_retornaElRestoConLosTotales() {
        // Given
        crearCapacidad("A", 1L, 2L, 3L);
        crearCapacidad("B", 1L, 2L, 3L);
        crearCapacidad("C", 1L, 2L, 3L);
        simularTecnologiasExistentes(TODAS_LAS_TECNOLOGIAS);

        // When
        CapacidadPaginaResponse pagina = listarConExito("?page=1&size=2");

        // Then
        assertThat(nombres(pagina)).containsExactly("C");
        assertThat(pagina.totalElements()).isEqualTo(3);
        assertThat(pagina.totalPages()).isEqualTo(2);
    }

    @ParameterizedTest
    @ValueSource(strings = {"asc", "desc"})
    void listarCapacidades_conEmpateEnCantidad_desempataPorIdEntrePaginas(String direction) {
        // Given
        crearCapacidad("Z", 1L, 2L, 3L);
        crearCapacidad("M", 1L, 2L, 3L);
        crearCapacidad("A", 1L, 2L, 3L);
        simularTecnologiasExistentes(TODAS_LAS_TECNOLOGIAS);
        simularTecnologiasExistentes(TODAS_LAS_TECNOLOGIAS);
        String orden = "&size=2&sortBy=cantidadTecnologias&direction=" + direction;

        // When
        List<String> primera = nombres(listarConExito("?page=0" + orden));
        List<String> segunda = nombres(listarConExito("?page=1" + orden));

        // Then
        assertThat(primera).containsExactly("Z", "M");
        assertThat(segunda).containsExactly("A");
    }

    @Test
    void listarCapacidades_retornaCadaCapacidadConIdYNombreDeSusTecnologias() {
        // Given
        Long id = crearCapacidad("Backend", 3L, 1L, 2L);
        simularTecnologiasExistentes(TODAS_LAS_TECNOLOGIAS);

        // When
        CapacidadPaginaResponse pagina = listarConExito("");

        // Then
        assertThat(pagina.content()).containsExactly(new CapacidadDetalleResponse(id, "Backend", DESCRIPCION, List.of(
                new TecnologiaResponse(1L, nombreTecnologia(1L)),
                new TecnologiaResponse(2L, nombreTecnologia(2L)),
                new TecnologiaResponse(3L, nombreTecnologia(3L)))));
    }

    @Test
    void listarCapacidades_conVariasCapacidades_consultaTecnologiasUnaSolaVez() {
        // Given
        crearCapacidad("A", 1L, 2L, 3L);
        crearCapacidad("B", 3L, 4L, 5L);
        simularTecnologiasExistentes(TODAS_LAS_TECNOLOGIAS);

        // When
        listarConExito("");

        // Then
        assertThat(contarPeticionesATecnologias()).isEqualTo(1);
    }

    @Test
    void listarCapacidades_sinCapacidades_responde200ConPaginaVaciaSinConsultarTecnologias() {
        // When
        CapacidadPaginaResponse pagina = listarConExito("");

        // Then
        assertThat(pagina).isEqualTo(new CapacidadPaginaResponse(List.of(), 0, 10, 0, 0));
        assertThat(contarPeticionesATecnologias()).isZero();
    }

    @Test
    void listarCapacidades_masAllaDeLaUltimaPagina_responde200SinContenidoYConLosTotales() {
        // Given
        crearCapacidad("A", 1L, 2L, 3L);

        // When
        CapacidadPaginaResponse pagina = listarConExito("?page=" + Integer.MAX_VALUE + "&size=50");

        // Then
        assertThat(pagina.content()).isEmpty();
        assertThat(pagina.totalElements()).isEqualTo(1);
    }

    @ParameterizedTest
    @ValueSource(strings = {"page=-1", "page=abc", "page=", "size=0", "size=51", "size=1.5"})
    void listarCapacidades_conPaginacionInvalida_responde400(String parametro) {
        verificarError(listar("?" + parametro), TechnicalMessage.INVALID_PAGINACION);
    }

    @ParameterizedTest
    @ValueSource(strings = {"sortBy=descripcion", "sortBy=", "direction=arriba", "sortBy=nombre;DROP TABLE capacidades"})
    void listarCapacidades_conOrdenInvalido_responde400(String parametro) {
        verificarError(listar("?" + parametro), TechnicalMessage.INVALID_ORDEN);
    }

    @Test
    void listarCapacidades_conServicioDeTecnologiasCaido_responde503() {
        // Given
        crearCapacidad("A", 1L, 2L, 3L);
        simularServicioDeTecnologiasCaido();

        // When / Then
        verificarError(listar(""), TechnicalMessage.TECNOLOGIA_SERVICE_ERROR);
    }

    @Test
    void apiDocs_documentaElListadoConTodasSusRespuestas() {
        webTestClient.get().uri("/v3/api-docs")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.paths['" + CAPACIDADES_PATH + "'].get.responses.keys()")
                .value(respuestas -> assertThat(respuestas.toString()).contains("200", "400", "500", "503"));
    }

    private Long crearCapacidad(String nombre, Long... tecnologiaIds) {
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

    private WebTestClient.ResponseSpec listar(String parametros) {
        return webTestClient.get().uri(CAPACIDADES_PATH + parametros).exchange();
    }

    private CapacidadPaginaResponse listarConExito(String parametros) {
        return listar(parametros)
                .expectStatus().isOk()
                .expectBody(CapacidadPaginaResponse.class)
                .returnResult()
                .getResponseBody();
    }

    private static List<String> nombres(CapacidadPaginaResponse pagina) {
        return pagina.content().stream().map(CapacidadDetalleResponse::nombre).toList();
    }
}
