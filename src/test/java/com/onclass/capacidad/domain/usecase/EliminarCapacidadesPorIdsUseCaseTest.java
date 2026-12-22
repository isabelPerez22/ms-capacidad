package com.onclass.capacidad.domain.usecase;

import com.onclass.capacidad.domain.enums.TechnicalMessage;
import com.onclass.capacidad.domain.exception.BusinessException;
import com.onclass.capacidad.domain.exception.TechnicalException;
import com.onclass.capacidad.domain.spi.CapacidadPersistencePort;
import com.onclass.capacidad.domain.spi.TecnologiaClientPort;
import com.onclass.capacidad.domain.spi.TransaccionPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;
import reactor.test.publisher.PublisherProbe;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EliminarCapacidadesPorIdsUseCaseTest {

    private static final List<Long> IDS = List.of(10L, 20L);
    private static final List<Long> HUERFANAS = List.of(1L, 2L);

    @Mock
    private CapacidadPersistencePort capacidadPersistencePort;

    @Mock
    private TecnologiaClientPort tecnologiaClientPort;

    private final TransaccionRegistrada transaccion = new TransaccionRegistrada();
    private CapacidadUseCase capacidadUseCase;

    @BeforeEach
    void setUp() {
        capacidadUseCase = new CapacidadUseCase(capacidadPersistencePort, tecnologiaClientPort, transaccion);
    }

    @Test
    void eliminarCapacidadesPorIds_conHuerfanas_ejecutaTodoEnOrdenDentroDeLaTransaccion() {
        // Given
        when(capacidadPersistencePort.findTecnologiaIdsHuerfanas(IDS))
                .thenReturn(Mono.just(HUERFANAS).doOnSubscribe(s -> transaccion.registrar("huérfanas")));
        when(capacidadPersistencePort.deleteAllByIds(IDS)).thenReturn(paso("borrar capacidades"));
        when(tecnologiaClientPort.deleteAllByIds(HUERFANAS)).thenReturn(paso("borrar tecnologías"));

        // When / Then
        StepVerifier.create(capacidadUseCase.eliminarCapacidadesPorIds(IDS)).verifyComplete();
        assertThat(transaccion.eventos).containsExactly(
                "inicio", "huérfanas", "borrar capacidades", "borrar tecnologías", "commit");
    }

    @Test
    void eliminarCapacidadesPorIds_sinHuerfanas_borraSinLlamarAlServicio() {
        // Given
        PublisherProbe<Void> borrado = PublisherProbe.empty();
        when(capacidadPersistencePort.findTecnologiaIdsHuerfanas(IDS)).thenReturn(Mono.just(List.of()));
        when(capacidadPersistencePort.deleteAllByIds(IDS)).thenReturn(borrado.mono());

        // When / Then
        StepVerifier.create(capacidadUseCase.eliminarCapacidadesPorIds(IDS)).verifyComplete();
        borrado.assertWasSubscribed();
        verifyNoInteractions(tecnologiaClientPort);
    }

    @Test
    void eliminarCapacidadesPorIds_conIdsRepetidos_losUsaUnaSolaVez() {
        // Given
        PublisherProbe<Void> borrado = PublisherProbe.empty();
        when(capacidadPersistencePort.findTecnologiaIdsHuerfanas(IDS)).thenReturn(Mono.just(List.of()));
        when(capacidadPersistencePort.deleteAllByIds(IDS)).thenReturn(borrado.mono());

        // When / Then
        StepVerifier.create(capacidadUseCase.eliminarCapacidadesPorIds(List.of(10L, 20L, 10L))).verifyComplete();
        borrado.assertWasSubscribed();
    }

    @Test
    void eliminarCapacidadesPorIds_cuandoFallaElServicio_elErrorLlegaALaTransaccion() {
        // Given
        TechnicalException servicioCaido = new TechnicalException(TechnicalMessage.TECNOLOGIA_SERVICE_ERROR);
        when(capacidadPersistencePort.findTecnologiaIdsHuerfanas(IDS)).thenReturn(Mono.just(HUERFANAS));
        when(capacidadPersistencePort.deleteAllByIds(IDS)).thenReturn(Mono.empty());
        when(tecnologiaClientPort.deleteAllByIds(HUERFANAS)).thenReturn(Mono.error(servicioCaido));

        // When / Then
        StepVerifier.create(capacidadUseCase.eliminarCapacidadesPorIds(IDS))
                .expectErrorMatches(servicioCaido::equals)
                .verify();
        assertThat(transaccion.eventos).containsExactly("inicio", "rollback");
    }

    @Test
    void eliminarCapacidadesPorIds_cuandoFallaElBorradoLocal_noLlamaAlServicio() {
        // Given
        TechnicalException errorInterno = new TechnicalException(TechnicalMessage.INTERNAL_ERROR);
        when(capacidadPersistencePort.findTecnologiaIdsHuerfanas(IDS)).thenReturn(Mono.just(HUERFANAS));
        when(capacidadPersistencePort.deleteAllByIds(IDS)).thenReturn(Mono.error(errorInterno));

        // When / Then
        StepVerifier.create(capacidadUseCase.eliminarCapacidadesPorIds(IDS))
                .expectErrorMatches(errorInterno::equals)
                .verify();
        verifyNoInteractions(tecnologiaClientPort);
    }

    @ParameterizedTest
    @NullAndEmptySource
    void eliminarCapacidadesPorIds_conIdsNulosOVacios_fallaConIdsInvalidos(List<Long> ids) {
        verificarIdsInvalidos(ids);
    }

    @Test
    void eliminarCapacidadesPorIds_conUnIdNoReconocido_fallaConIdsInvalidos() {
        verificarIdsInvalidos(Arrays.asList(1L, null));
    }

    private void verificarIdsInvalidos(List<Long> ids) {
        // When / Then
        StepVerifier.create(capacidadUseCase.eliminarCapacidadesPorIds(ids))
                .expectErrorSatisfies(error -> {
                    assertThat(error).isInstanceOf(BusinessException.class);
                    assertThat(((BusinessException) error).getTechnicalMessage())
                            .isEqualTo(TechnicalMessage.INVALID_IDS);
                })
                .verify();
        assertThat(transaccion.eventos).isEmpty();
        verifyNoInteractions(capacidadPersistencePort, tecnologiaClientPort);
    }

    private Mono<Void> paso(String nombre) {
        return Mono.fromRunnable(() -> transaccion.registrar(nombre));
    }

    /** Transacción simulada que registra su inicio, su final y los pasos que ocurren entre ambos. */
    private static final class TransaccionRegistrada implements TransaccionPort {

        private final List<String> eventos = new ArrayList<>();

        @Override
        public <T> Mono<T> ejecutar(Mono<T> operacion) {
            return Mono.defer(() -> {
                registrar("inicio");
                return operacion
                        .doOnSuccess(resultado -> registrar("commit"))
                        .doOnError(error -> registrar("rollback"));
            });
        }

        private void registrar(String evento) {
            eventos.add(evento);
        }
    }
}
