package com.onclass.capacidad.infrastructure.adapters.persistence.adapter;

import com.onclass.capacidad.domain.enums.CampoOrden;
import com.onclass.capacidad.domain.enums.DireccionOrden;
import com.onclass.capacidad.domain.enums.TechnicalMessage;
import com.onclass.capacidad.domain.exception.TechnicalException;
import com.onclass.capacidad.domain.model.Capacidad;
import com.onclass.capacidad.domain.model.ConsultaCapacidades;
import com.onclass.capacidad.domain.model.Pagina;
import com.onclass.capacidad.infrastructure.adapters.persistence.entity.CapacidadEntity;
import com.onclass.capacidad.infrastructure.adapters.persistence.entity.CapacidadTecnologiaEntity;
import com.onclass.capacidad.infrastructure.adapters.persistence.mapper.CapacidadEntityMapper;
import com.onclass.capacidad.infrastructure.adapters.persistence.repository.CapacidadEliminacionRepository;
import com.onclass.capacidad.infrastructure.adapters.persistence.repository.CapacidadPaginaRepository;
import com.onclass.capacidad.infrastructure.adapters.persistence.repository.CapacidadRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentMatchers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.r2dbc.core.R2dbcEntityOperations;
import org.springframework.data.relational.core.query.Query;
import org.springframework.transaction.CannotCreateTransactionException;
import org.springframework.transaction.reactive.TransactionalOperator;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CapacidadPersistenceAdapterTest {

    private static final String NOMBRE = "Backend Java";
    private static final String DESCRIPCION = "Desarrollo de servicios reactivos";
    private static final List<Long> TECNOLOGIAS = List.of(1L, 2L, 3L);
    private static final long ID_GENERADO = 10L;
    private static final Capacidad CAPACIDAD_NUEVA = new Capacidad(null, NOMBRE, DESCRIPCION, TECNOLOGIAS);
    private static final ConsultaCapacidades CONSULTA =
            new ConsultaCapacidades(0, 10, CampoOrden.NOMBRE, DireccionOrden.ASCENDENTE);

    @Mock
    private CapacidadRepository capacidadRepository;

    @Mock
    private CapacidadPaginaRepository capacidadPaginaRepository;

    @Mock
    private CapacidadEliminacionRepository capacidadEliminacionRepository;

    @Mock
    private R2dbcEntityOperations entityOperations;

    @Mock
    private TransactionalOperator transactionalOperator;

    private CapacidadPersistenceAdapter adapter;

    @BeforeEach
    void setUp() {
        adapter = new CapacidadPersistenceAdapter(
                capacidadRepository, capacidadPaginaRepository, capacidadEliminacionRepository, entityOperations,
                new CapacidadEntityMapper(), transactionalOperator);
    }

    @Test
    void save_conCapacidadNueva_retornaElModeloConIdYTecnologias() {
        // Given
        simularTransaccion();
        simularCapacidadGuardada();
        simularAsociacionesGuardadas();

        // When / Then
        StepVerifier.create(adapter.save(CAPACIDAD_NUEVA))
                .expectNext(new Capacidad(ID_GENERADO, NOMBRE, DESCRIPCION, TECNOLOGIAS))
                .verifyComplete();
    }

    @Test
    void save_conCapacidadNueva_guardaUnaAsociacionPorTecnologiaConElIdGenerado() {
        // Given
        simularTransaccion();
        simularCapacidadGuardada();
        simularAsociacionesGuardadas();

        // When / Then
        StepVerifier.create(adapter.save(CAPACIDAD_NUEVA))
                .expectNextCount(1)
                .verifyComplete();
        TECNOLOGIAS.forEach(tecnologiaId ->
                verify(entityOperations).insert(new CapacidadTecnologiaEntity(ID_GENERADO, tecnologiaId)));
    }

    @Test
    void save_cuandoFallaElGuardadoDeLaCapacidad_convierteElErrorEnTechnicalException() {
        // Given
        simularTransaccion();
        when(capacidadRepository.save(any())).thenReturn(Mono.error(new DataIntegrityViolationException("not null")));

        // When / Then
        verificarErrorInterno(adapter.save(CAPACIDAD_NUEVA));
    }

    @Test
    void save_cuandoFallaElGuardadoDeUnaAsociacion_convierteElErrorEnTechnicalException() {
        // Given
        simularTransaccion();
        simularCapacidadGuardada();
        when(entityOperations.insert(any(CapacidadTecnologiaEntity.class)))
                .thenReturn(Mono.error(new DataIntegrityViolationException("llave duplicada")));

        // When / Then
        verificarErrorInterno(adapter.save(CAPACIDAD_NUEVA));
    }

    @Test
    void save_cuandoNoSePuedeAbrirLaTransaccion_convierteElErrorEnTechnicalException() {
        // Given
        when(capacidadRepository.save(any())).thenReturn(Mono.empty());
        when(transactionalOperator.transactional(ArgumentMatchers.<Mono<Capacidad>>any()))
                .thenReturn(Mono.error(new CannotCreateTransactionException("sin conexión")));

        // When / Then
        verificarErrorInterno(adapter.save(CAPACIDAD_NUEVA));
    }

    @Test
    void findPage_conResultados_retornaLasCapacidadesEnOrdenConSusTecnologias() {
        // Given
        simularEntidadesDeLaPagina(new CapacidadEntity(20L, "A", DESCRIPCION), new CapacidadEntity(10L, "B", DESCRIPCION));
        when(capacidadRepository.count()).thenReturn(Mono.just(7L));
        when(entityOperations.select(any(Query.class), eq(CapacidadTecnologiaEntity.class))).thenReturn(Flux.just(
                new CapacidadTecnologiaEntity(10L, 1L), new CapacidadTecnologiaEntity(20L, 1L),
                new CapacidadTecnologiaEntity(20L, 2L)));

        // When / Then
        StepVerifier.create(adapter.findPage(CONSULTA))
                .expectNext(new Pagina<>(List.of(
                        new Capacidad(20L, "A", DESCRIPCION, List.of(1L, 2L)),
                        new Capacidad(10L, "B", DESCRIPCION, List.of(1L))), 0, 10, 7))
                .verifyComplete();
    }

    @Test
    void findPage_sinResultados_retornaPaginaVaciaSinConsultarAsociaciones() {
        // Given
        simularEntidadesDeLaPagina();
        when(capacidadRepository.count()).thenReturn(Mono.just(0L));

        // When / Then
        StepVerifier.create(adapter.findPage(CONSULTA))
                .expectNext(new Pagina<>(List.of(), 0, 10, 0))
                .verifyComplete();
        verifyNoInteractions(entityOperations);
    }

    @Test
    void findPage_cuandoFallaLaBaseDeDatos_convierteElErrorEnTechnicalException() {
        // Given
        simularEntidadesDeLaPagina();
        when(capacidadRepository.count()).thenReturn(Mono.error(new DataAccessResourceFailureException("sin conexión")));

        // When / Then
        verificarErrorInterno(adapter.findPage(CONSULTA));
    }

    @Test
    void findAllByIds_conIdsExistentes_retornaLasCapacidadesConSusTecnologias() {
        // Given
        List<Long> ids = List.of(10L, 20L);
        when(capacidadRepository.findAllById(ids)).thenReturn(Flux.just(
                new CapacidadEntity(10L, "A", DESCRIPCION), new CapacidadEntity(20L, "B", DESCRIPCION)));
        when(entityOperations.select(any(Query.class), eq(CapacidadTecnologiaEntity.class))).thenReturn(Flux.just(
                new CapacidadTecnologiaEntity(20L, 1L), new CapacidadTecnologiaEntity(10L, 2L)));

        // When / Then
        StepVerifier.create(adapter.findAllByIds(ids))
                .expectNext(List.of(
                        new Capacidad(10L, "A", DESCRIPCION, List.of(2L)),
                        new Capacidad(20L, "B", DESCRIPCION, List.of(1L))))
                .verifyComplete();
    }

    @Test
    void findAllByIds_sinCoincidencias_retornaListaVaciaSinConsultarAsociaciones() {
        // Given
        List<Long> ids = List.of(99L);
        when(capacidadRepository.findAllById(ids)).thenReturn(Flux.empty());

        // When / Then
        StepVerifier.create(adapter.findAllByIds(ids))
                .expectNext(List.of())
                .verifyComplete();
        verifyNoInteractions(entityOperations);
    }

    @Test
    void findAllByIds_cuandoFallaLaBaseDeDatos_convierteElErrorEnTechnicalException() {
        // Given
        List<Long> ids = List.of(1L);
        when(capacidadRepository.findAllById(ids))
                .thenReturn(Flux.error(new DataAccessResourceFailureException("sin conexión")));

        // When / Then
        verificarErrorInterno(adapter.findAllByIds(ids));
    }

    @Test
    void findTecnologiaIdsHuerfanas_retornaLosIdsEncontrados() {
        // Given
        List<Long> ids = List.of(10L);
        when(capacidadEliminacionRepository.findTecnologiaIdsHuerfanas(ids)).thenReturn(Flux.just(1L, 2L));

        // When / Then
        StepVerifier.create(adapter.findTecnologiaIdsHuerfanas(ids))
                .expectNext(List.of(1L, 2L))
                .verifyComplete();
    }

    @Test
    void findTecnologiaIdsHuerfanas_cuandoFallaLaBaseDeDatos_convierteElErrorEnTechnicalException() {
        // Given
        List<Long> ids = List.of(10L);
        when(capacidadEliminacionRepository.findTecnologiaIdsHuerfanas(ids))
                .thenReturn(Flux.error(new DataAccessResourceFailureException("sin conexión")));

        // When / Then
        verificarErrorInterno(adapter.findTecnologiaIdsHuerfanas(ids));
    }

    @Test
    void deleteAllByIds_cuandoFallaLaBaseDeDatos_convierteElErrorEnTechnicalException() {
        // Given
        List<Long> ids = List.of(10L);
        when(capacidadEliminacionRepository.deleteAllByIds(ids))
                .thenReturn(Mono.error(new DataAccessResourceFailureException("sin conexión")));

        // When / Then
        verificarErrorInterno(adapter.deleteAllByIds(ids));
    }

    private void simularEntidadesDeLaPagina(CapacidadEntity... entities) {
        when(capacidadPaginaRepository.findPage(CONSULTA)).thenReturn(Flux.just(entities));
    }

    private static void verificarErrorInterno(Mono<?> resultado) {
        StepVerifier.create(resultado)
                .expectErrorSatisfies(error -> {
                    assertThat(error).isInstanceOf(TechnicalException.class)
                            .hasMessage(TechnicalMessage.INTERNAL_ERROR.getMessage());
                    assertThat(((TechnicalException) error).getTechnicalMessage())
                            .isEqualTo(TechnicalMessage.INTERNAL_ERROR);
                })
                .verify();
    }

    private void simularTransaccion() {
        when(transactionalOperator.transactional(ArgumentMatchers.<Mono<Capacidad>>any()))
                .thenAnswer(invocacion -> invocacion.getArgument(0));
    }

    private void simularCapacidadGuardada() {
        when(capacidadRepository.save(new CapacidadEntity(null, NOMBRE, DESCRIPCION)))
                .thenReturn(Mono.just(new CapacidadEntity(ID_GENERADO, NOMBRE, DESCRIPCION)));
    }

    private void simularAsociacionesGuardadas() {
        when(entityOperations.insert(any(CapacidadTecnologiaEntity.class)))
                .thenAnswer(invocacion -> Mono.just(invocacion.getArgument(0)));
    }
}
