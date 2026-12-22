package com.onclass.capacidad.domain.usecase;

import com.onclass.capacidad.domain.enums.TechnicalMessage;
import com.onclass.capacidad.domain.exception.BusinessException;
import com.onclass.capacidad.domain.exception.TechnicalException;
import com.onclass.capacidad.domain.model.Capacidad;
import com.onclass.capacidad.domain.model.CapacidadDetalle;
import com.onclass.capacidad.domain.model.Tecnologia;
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

import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ConsultarCapacidadesPorIdsUseCaseTest {

    private static final List<Long> IDS = List.of(10L, 20L);
    private static final Tecnologia JAVA = new Tecnologia(1L, "Java");
    private static final Tecnologia SPRING = new Tecnologia(2L, "Spring");
    private static final Tecnologia MYSQL = new Tecnologia(3L, "MySQL");
    private static final Tecnologia ANGULAR = new Tecnologia(4L, "Angular");
    private static final Capacidad BACKEND = new Capacidad(10L, "Backend", "Servicios", List.of(1L, 2L, 3L));
    private static final Capacidad FULLSTACK = new Capacidad(20L, "Fullstack", "Web", List.of(1L, 3L, 4L));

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
    void consultarCapacidadesPorIds_conIdsExistentes_retornaLasCapacidadesConSusTecnologias() {
        // Given
        when(capacidadPersistencePort.findAllByIds(IDS)).thenReturn(Mono.just(List.of(BACKEND, FULLSTACK)));
        when(tecnologiaClientPort.findAllByIds(anyList()))
                .thenReturn(Mono.just(List.of(JAVA, SPRING, MYSQL, ANGULAR)));

        // When / Then
        StepVerifier.create(capacidadUseCase.consultarCapacidadesPorIds(IDS))
                .expectNext(List.of(
                        new CapacidadDetalle(10L, "Backend", "Servicios", List.of(JAVA, SPRING, MYSQL)),
                        new CapacidadDetalle(20L, "Fullstack", "Web", List.of(JAVA, MYSQL, ANGULAR))))
                .verifyComplete();
    }

    @Test
    void consultarCapacidadesPorIds_conTecnologiasCompartidas_llamaUnaSolaVezAlServicioConIdsSinRepetir() {
        // Given
        when(capacidadPersistencePort.findAllByIds(IDS)).thenReturn(Mono.just(List.of(BACKEND, FULLSTACK)));
        when(tecnologiaClientPort.findAllByIds(anyList())).thenReturn(Mono.just(List.of(JAVA)));

        // When
        StepVerifier.create(capacidadUseCase.consultarCapacidadesPorIds(IDS))
                .expectNextCount(1)
                .verifyComplete();

        // Then
        verify(tecnologiaClientPort, times(1)).findAllByIds(anyList());
        verify(tecnologiaClientPort).findAllByIds(List.of(1L, 2L, 3L, 4L));
    }

    @Test
    void consultarCapacidadesPorIds_sinCoincidencias_retornaListaVaciaSinLlamarAlServicio() {
        // Given
        when(capacidadPersistencePort.findAllByIds(IDS)).thenReturn(Mono.just(List.of()));

        // When / Then
        StepVerifier.create(capacidadUseCase.consultarCapacidadesPorIds(IDS))
                .expectNext(List.of())
                .verifyComplete();
        verifyNoInteractions(tecnologiaClientPort);
    }

    @Test
    void consultarCapacidadesPorIds_conServicioDeTecnologiasCaido_propagaElError() {
        // Given
        TechnicalException servicioCaido = new TechnicalException(TechnicalMessage.TECNOLOGIA_SERVICE_ERROR);
        when(capacidadPersistencePort.findAllByIds(IDS)).thenReturn(Mono.just(List.of(BACKEND)));
        when(tecnologiaClientPort.findAllByIds(anyList())).thenReturn(Mono.error(servicioCaido));

        // When / Then
        StepVerifier.create(capacidadUseCase.consultarCapacidadesPorIds(IDS))
                .expectErrorMatches(servicioCaido::equals)
                .verify();
    }

    @ParameterizedTest
    @NullAndEmptySource
    void consultarCapacidadesPorIds_conIdsNulosOVacios_fallaConIdsInvalidos(List<Long> ids) {
        verificarIdsInvalidos(ids);
    }

    @Test
    void consultarCapacidadesPorIds_conUnIdNoReconocido_fallaConIdsInvalidos() {
        verificarIdsInvalidos(Arrays.asList(1L, null));
    }

    private void verificarIdsInvalidos(List<Long> ids) {
        // When / Then
        StepVerifier.create(capacidadUseCase.consultarCapacidadesPorIds(ids))
                .expectErrorSatisfies(error -> {
                    assertThat(error).isInstanceOf(BusinessException.class);
                    assertThat(((BusinessException) error).getTechnicalMessage())
                            .isEqualTo(TechnicalMessage.INVALID_IDS);
                })
                .verify();
        verifyNoInteractions(capacidadPersistencePort, tecnologiaClientPort);
    }
}
