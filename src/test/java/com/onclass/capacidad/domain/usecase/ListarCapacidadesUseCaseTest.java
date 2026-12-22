package com.onclass.capacidad.domain.usecase;

import com.onclass.capacidad.domain.enums.CampoOrden;
import com.onclass.capacidad.domain.enums.DireccionOrden;
import com.onclass.capacidad.domain.enums.TechnicalMessage;
import com.onclass.capacidad.domain.exception.BusinessException;
import com.onclass.capacidad.domain.exception.TechnicalException;
import com.onclass.capacidad.domain.model.Capacidad;
import com.onclass.capacidad.domain.model.CapacidadDetalle;
import com.onclass.capacidad.domain.model.ConsultaCapacidades;
import com.onclass.capacidad.domain.model.Pagina;
import com.onclass.capacidad.domain.model.Tecnologia;
import com.onclass.capacidad.domain.spi.CapacidadPersistencePort;
import com.onclass.capacidad.domain.spi.TecnologiaClientPort;
import com.onclass.capacidad.domain.spi.TransaccionPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ListarCapacidadesUseCaseTest {

    private static final int TAMANIO = 10;
    private static final ConsultaCapacidades CONSULTA = consulta(0, TAMANIO);
    private static final Tecnologia JAVA = new Tecnologia(1L, "Java");
    private static final Tecnologia SPRING = new Tecnologia(2L, "Spring");
    private static final Tecnologia MYSQL = new Tecnologia(3L, "MySQL");
    private static final Tecnologia ANGULAR = new Tecnologia(4L, "Angular");
    private static final Capacidad BACKEND = new Capacidad(20L, "Backend", "Servicios", List.of(1L, 2L, 3L));
    private static final Capacidad FULLSTACK = new Capacidad(10L, "Fullstack", "Web", List.of(1L, 3L, 4L));

    @Mock
    private CapacidadPersistencePort capacidadPersistencePort;

    @Mock
    private TecnologiaClientPort tecnologiaClientPort;

    @Mock
    private TransaccionPort transaccionPort;

    private CapacidadUseCase capacidadUseCase;

    @BeforeEach
    void setUp() {
        capacidadUseCase = new CapacidadUseCase(capacidadPersistencePort, tecnologiaClientPort, transaccionPort);
    }

    @Test
    void listarCapacidades_conResultados_armaLaPaginaConLasTecnologiasEnElOrdenRecibido() {
        // Given
        simularPagina(List.of(BACKEND, FULLSTACK), 2);
        // El servicio responde en otro orden, que no debe alterar el de la página
        simularTecnologias(List.of(ANGULAR, MYSQL, SPRING, JAVA));

        // When / Then
        StepVerifier.create(capacidadUseCase.listarCapacidades(CONSULTA))
                .expectNext(new Pagina<>(List.of(
                        new CapacidadDetalle(20L, "Backend", "Servicios", List.of(JAVA, SPRING, MYSQL)),
                        new CapacidadDetalle(10L, "Fullstack", "Web", List.of(JAVA, MYSQL, ANGULAR))),
                        0, TAMANIO, 2))
                .verifyComplete();
    }

    @Test
    void listarCapacidades_conTecnologiasCompartidas_llamaUnaSolaVezAlServicioConIdsSinRepetir() {
        // Given
        simularPagina(List.of(BACKEND, FULLSTACK), 2);
        simularTecnologias(List.of(JAVA, SPRING, MYSQL, ANGULAR));

        // When
        StepVerifier.create(capacidadUseCase.listarCapacidades(CONSULTA))
                .expectNextCount(1)
                .verifyComplete();

        // Then
        verify(tecnologiaClientPort, times(1)).findAllByIds(anyList());
        verify(tecnologiaClientPort).findAllByIds(List.of(1L, 2L, 3L, 4L));
    }

    @ParameterizedTest
    @CsvSource({"0, 0", "1, 1", "10, 1", "11, 2", "20, 2", "21, 3"})
    void listarCapacidades_calculaElTotalDePaginasRedondeandoHaciaArriba(long totalElementos, long totalPaginas) {
        // Given
        simularPagina(List.of(), totalElementos);

        // When / Then
        StepVerifier.create(capacidadUseCase.listarCapacidades(CONSULTA))
                .assertNext(pagina -> assertThat(pagina.totalPaginas()).isEqualTo(totalPaginas))
                .verifyComplete();
    }

    @Test
    void listarCapacidades_conPaginaVacia_retornaContenidoVacioSinLlamarAlServicio() {
        // Given
        simularPagina(List.of(), 0);

        // When / Then
        StepVerifier.create(capacidadUseCase.listarCapacidades(CONSULTA))
                .expectNext(new Pagina<>(List.of(), 0, TAMANIO, 0))
                .verifyComplete();
        verifyNoInteractions(tecnologiaClientPort);
    }

    @Test
    void listarCapacidades_conTecnologiaQueYaNoExiste_laOmiteDeLaCapacidad() {
        // Given
        simularPagina(List.of(BACKEND), 1);
        simularTecnologias(List.of(JAVA, MYSQL));

        // When / Then
        StepVerifier.create(capacidadUseCase.listarCapacidades(CONSULTA))
                .assertNext(pagina -> assertThat(pagina.contenido().get(0).tecnologias())
                        .containsExactly(JAVA, MYSQL))
                .verifyComplete();
    }

    @Test
    void listarCapacidades_conServicioDeTecnologiasCaido_propagaElError() {
        // Given
        TechnicalException servicioCaido = new TechnicalException(TechnicalMessage.TECNOLOGIA_SERVICE_ERROR);
        simularPagina(List.of(BACKEND), 1);
        when(tecnologiaClientPort.findAllByIds(anyList())).thenReturn(Mono.error(servicioCaido));

        // When / Then
        StepVerifier.create(capacidadUseCase.listarCapacidades(CONSULTA))
                .expectErrorMatches(servicioCaido::equals)
                .verify();
    }

    @ParameterizedTest
    @ValueSource(ints = {ConsultaCapacidades.TAMANIO_MINIMO, ConsultaCapacidades.TAMANIO_MAXIMO})
    void listarCapacidades_conTamanioEnElLimite_consultaLaPagina(int tamanio) {
        // Given
        ConsultaCapacidades consulta = consulta(0, tamanio);
        when(capacidadPersistencePort.findPage(consulta))
                .thenReturn(Mono.just(new Pagina<>(List.of(), 0, tamanio, 0)));

        // When / Then
        StepVerifier.create(capacidadUseCase.listarCapacidades(consulta))
                .expectNextCount(1)
                .verifyComplete();
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(ints = {ConsultaCapacidades.TAMANIO_MINIMO - 1, ConsultaCapacidades.TAMANIO_MAXIMO + 1})
    void listarCapacidades_conTamanioInvalido_fallaConPaginacionInvalida(Integer tamanio) {
        verificarFallaSinLlamarPuertos(consulta(0, tamanio), TechnicalMessage.INVALID_PAGINACION);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(ints = ConsultaCapacidades.PAGINA_MINIMA - 1)
    void listarCapacidades_conPaginaInvalida_fallaConPaginacionInvalida(Integer pagina) {
        verificarFallaSinLlamarPuertos(consulta(pagina, TAMANIO), TechnicalMessage.INVALID_PAGINACION);
    }

    @Test
    void listarCapacidades_sinCampoDeOrdenReconocido_fallaConOrdenInvalido() {
        verificarFallaSinLlamarPuertos(
                new ConsultaCapacidades(0, TAMANIO, null, DireccionOrden.ASCENDENTE), TechnicalMessage.INVALID_ORDEN);
    }

    @Test
    void listarCapacidades_sinDireccionReconocida_fallaConOrdenInvalido() {
        verificarFallaSinLlamarPuertos(
                new ConsultaCapacidades(0, TAMANIO, CampoOrden.NOMBRE, null), TechnicalMessage.INVALID_ORDEN);
    }

    private void verificarFallaSinLlamarPuertos(ConsultaCapacidades consulta, TechnicalMessage esperado) {
        // When / Then
        StepVerifier.create(capacidadUseCase.listarCapacidades(consulta))
                .expectErrorSatisfies(error -> {
                    assertThat(error).isInstanceOf(BusinessException.class);
                    assertThat(((BusinessException) error).getTechnicalMessage()).isEqualTo(esperado);
                })
                .verify();
        verifyNoInteractions(capacidadPersistencePort, tecnologiaClientPort);
    }

    private void simularPagina(List<Capacidad> capacidades, long totalElementos) {
        when(capacidadPersistencePort.findPage(CONSULTA))
                .thenReturn(Mono.just(new Pagina<>(capacidades, 0, TAMANIO, totalElementos)));
    }

    private void simularTecnologias(List<Tecnologia> tecnologias) {
        when(tecnologiaClientPort.findAllByIds(anyList())).thenReturn(Mono.just(tecnologias));
    }

    private static ConsultaCapacidades consulta(Integer pagina, Integer tamanio) {
        return new ConsultaCapacidades(pagina, tamanio, CampoOrden.NOMBRE, DireccionOrden.ASCENDENTE);
    }
}
