package com.onclass.capacidad.infrastructure.adapters.persistence.adapter;

import com.onclass.capacidad.domain.enums.TechnicalMessage;
import com.onclass.capacidad.domain.exception.TechnicalException;
import com.onclass.capacidad.domain.model.Capacidad;
import com.onclass.capacidad.infrastructure.adapters.persistence.entity.CapacidadEntity;
import com.onclass.capacidad.infrastructure.adapters.persistence.entity.CapacidadTecnologiaEntity;
import com.onclass.capacidad.infrastructure.adapters.persistence.mapper.CapacidadEntityMapper;
import com.onclass.capacidad.infrastructure.adapters.persistence.repository.CapacidadRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentMatchers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.r2dbc.core.R2dbcEntityOperations;
import org.springframework.transaction.CannotCreateTransactionException;
import org.springframework.transaction.reactive.TransactionalOperator;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CapacidadPersistenceAdapterTest {

    private static final String NOMBRE = "Backend Java";
    private static final String DESCRIPCION = "Desarrollo de servicios reactivos";
    private static final List<Long> TECNOLOGIAS = List.of(1L, 2L, 3L);
    private static final long ID_GENERADO = 10L;
    private static final Capacidad CAPACIDAD_NUEVA = new Capacidad(null, NOMBRE, DESCRIPCION, TECNOLOGIAS);

    @Mock
    private CapacidadRepository capacidadRepository;

    @Mock
    private R2dbcEntityOperations entityOperations;

    @Mock
    private TransactionalOperator transactionalOperator;

    private CapacidadPersistenceAdapter adapter;

    @BeforeEach
    void setUp() {
        adapter = new CapacidadPersistenceAdapter(
                capacidadRepository, entityOperations, new CapacidadEntityMapper(), transactionalOperator);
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
        verificarErrorInterno();
    }

    @Test
    void save_cuandoFallaElGuardadoDeUnaAsociacion_convierteElErrorEnTechnicalException() {
        // Given
        simularTransaccion();
        simularCapacidadGuardada();
        when(entityOperations.insert(any(CapacidadTecnologiaEntity.class)))
                .thenReturn(Mono.error(new DataIntegrityViolationException("llave duplicada")));

        // When / Then
        verificarErrorInterno();
    }

    @Test
    void save_cuandoNoSePuedeAbrirLaTransaccion_convierteElErrorEnTechnicalException() {
        // Given
        when(capacidadRepository.save(any())).thenReturn(Mono.empty());
        when(transactionalOperator.transactional(ArgumentMatchers.<Mono<Capacidad>>any()))
                .thenReturn(Mono.error(new CannotCreateTransactionException("sin conexión")));

        // When / Then
        verificarErrorInterno();
    }

    private void verificarErrorInterno() {
        StepVerifier.create(adapter.save(CAPACIDAD_NUEVA))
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
