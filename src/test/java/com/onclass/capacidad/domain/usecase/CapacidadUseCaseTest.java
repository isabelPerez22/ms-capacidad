package com.onclass.capacidad.domain.usecase;

import com.onclass.capacidad.domain.enums.TechnicalMessage;
import com.onclass.capacidad.domain.exception.BusinessException;
import com.onclass.capacidad.domain.exception.TechnicalException;
import com.onclass.capacidad.domain.model.Capacidad;
import com.onclass.capacidad.domain.spi.CapacidadPersistencePort;
import com.onclass.capacidad.domain.spi.TecnologiaClientPort;
import com.onclass.capacidad.domain.spi.TransaccionPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.LongStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CapacidadUseCaseTest {

    private static final String NOMBRE_VALIDO = "Backend Java";
    private static final String DESCRIPCION_VALIDA = "Desarrollo de servicios reactivos";
    private static final List<Long> TECNOLOGIAS_VALIDAS = List.of(1L, 2L, 3L);
    private static final long ID_GENERADO = 10L;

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
    void registrarCapacidad_conDatosValidos_guardaYRetornaLaCapacidadConId() {
        // Given
        Capacidad capacidad = capacidad(NOMBRE_VALIDO, DESCRIPCION_VALIDA, TECNOLOGIAS_VALIDAS);
        simularTecnologiasExistentesYGuardadoExitoso();

        // When / Then
        StepVerifier.create(capacidadUseCase.registrarCapacidad(capacidad))
                .expectNext(new Capacidad(ID_GENERADO, NOMBRE_VALIDO, DESCRIPCION_VALIDA, TECNOLOGIAS_VALIDAS))
                .verifyComplete();
    }

    @Test
    void registrarCapacidad_conEspaciosAlrededor_guardaLosTextosRecortados() {
        // Given
        Capacidad capacidad = capacidad(
                "  " + NOMBRE_VALIDO + "  ", "  " + DESCRIPCION_VALIDA + "  ", TECNOLOGIAS_VALIDAS);
        simularTecnologiasExistentesYGuardadoExitoso();

        // When / Then
        StepVerifier.create(capacidadUseCase.registrarCapacidad(capacidad))
                .expectNextCount(1)
                .verifyComplete();
        verify(capacidadPersistencePort).save(capacidad(NOMBRE_VALIDO, DESCRIPCION_VALIDA, TECNOLOGIAS_VALIDAS));
    }

    @ParameterizedTest
    @ValueSource(ints = {Capacidad.MINIMO_TECNOLOGIAS, Capacidad.MAXIMO_TECNOLOGIAS})
    void registrarCapacidad_conCantidadDeTecnologiasEnElLimite_registraLaCapacidad(int cantidad) {
        // Given
        List<Long> ids = idsConsecutivos(cantidad);
        simularTecnologiasExistentesYGuardadoExitoso();

        // When / Then
        StepVerifier.create(capacidadUseCase.registrarCapacidad(capacidad(NOMBRE_VALIDO, DESCRIPCION_VALIDA, ids)))
                .assertNext(registrada -> assertThat(registrada.tecnologiaIds()).isEqualTo(ids))
                .verifyComplete();
    }

    @Test
    void registrarCapacidad_conMenosTecnologiasDelMinimo_fallaConMinimoDeTecnologias() {
        verificarFallaSinLlamarPuertos(
                capacidadConTecnologias(idsConsecutivos(Capacidad.MINIMO_TECNOLOGIAS - 1)),
                TechnicalMessage.TECNOLOGIAS_MIN);
    }

    @ParameterizedTest
    @NullAndEmptySource
    void registrarCapacidad_sinTecnologias_fallaConMinimoDeTecnologias(List<Long> ids) {
        verificarFallaSinLlamarPuertos(capacidadConTecnologias(ids), TechnicalMessage.TECNOLOGIAS_MIN);
    }

    @Test
    void registrarCapacidad_conMasTecnologiasDelMaximo_fallaConMaximoDeTecnologias() {
        verificarFallaSinLlamarPuertos(
                capacidadConTecnologias(idsConsecutivos(Capacidad.MAXIMO_TECNOLOGIAS + 1)),
                TechnicalMessage.TECNOLOGIAS_MAX);
    }

    @Test
    void registrarCapacidad_conTecnologiasRepetidas_fallaConTecnologiasDuplicadas() {
        verificarFallaSinLlamarPuertos(
                capacidadConTecnologias(List.of(1L, 2L, 3L, 2L)), TechnicalMessage.TECNOLOGIAS_DUPLICADAS);
    }

    @Test
    void registrarCapacidad_conUnIdDeTecnologiaNulo_fallaConSolicitudInvalida() {
        verificarFallaSinLlamarPuertos(
                capacidadConTecnologias(Arrays.asList(1L, null, 3L)), TechnicalMessage.INVALID_REQUEST);
    }

    @Test
    void registrarCapacidad_conCapacidadNula_fallaConSolicitudInvalida() {
        verificarFallaSinLlamarPuertos(null, TechnicalMessage.INVALID_REQUEST);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = "   ")
    void registrarCapacidad_conNombreNuloVacioOEnBlanco_fallaConNombreInvalido(String nombre) {
        verificarFallaSinLlamarPuertos(
                capacidad(nombre, DESCRIPCION_VALIDA, TECNOLOGIAS_VALIDAS), TechnicalMessage.INVALID_NOMBRE);
    }

    @Test
    void registrarCapacidad_conNombreQueSuperaLaLongitudMaxima_fallaConNombreInvalido() {
        String nombreLargo = texto(Capacidad.LONGITUD_MAXIMA_NOMBRE + 1);
        verificarFallaSinLlamarPuertos(
                capacidad(nombreLargo, DESCRIPCION_VALIDA, TECNOLOGIAS_VALIDAS), TechnicalMessage.INVALID_NOMBRE);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = "   ")
    void registrarCapacidad_conDescripcionNulaVaciaOEnBlanco_fallaConDescripcionInvalida(String descripcion) {
        verificarFallaSinLlamarPuertos(
                capacidad(NOMBRE_VALIDO, descripcion, TECNOLOGIAS_VALIDAS), TechnicalMessage.INVALID_DESCRIPCION);
    }

    @Test
    void registrarCapacidad_conDescripcionQueSuperaLaLongitudMaxima_fallaConDescripcionInvalida() {
        String descripcionLarga = texto(Capacidad.LONGITUD_MAXIMA_DESCRIPCION + 1);
        verificarFallaSinLlamarPuertos(
                capacidad(NOMBRE_VALIDO, descripcionLarga, TECNOLOGIAS_VALIDAS), TechnicalMessage.INVALID_DESCRIPCION);
    }

    @Test
    void registrarCapacidad_conTextosEnLongitudMaxima_registraLaCapacidad() {
        // Given
        String nombreLimite = texto(Capacidad.LONGITUD_MAXIMA_NOMBRE);
        String descripcionLimite = texto(Capacidad.LONGITUD_MAXIMA_DESCRIPCION);
        simularTecnologiasExistentesYGuardadoExitoso();

        // When / Then
        StepVerifier.create(capacidadUseCase.registrarCapacidad(
                        capacidad(nombreLimite, descripcionLimite, TECNOLOGIAS_VALIDAS)))
                .expectNext(new Capacidad(ID_GENERADO, nombreLimite, descripcionLimite, TECNOLOGIAS_VALIDAS))
                .verifyComplete();
    }

    @Test
    void registrarCapacidad_conTecnologiasInexistentes_fallaIndicandoCualesYNoGuarda() {
        // Given
        when(tecnologiaClientPort.findExistingIds(List.of(1L, 98L, 3L, 99L))).thenReturn(Mono.just(Set.of(1L, 3L)));

        // When / Then
        StepVerifier.create(capacidadUseCase.registrarCapacidad(
                        capacidadConTecnologias(List.of(1L, 98L, 3L, 99L))))
                .expectErrorSatisfies(error -> {
                    assertBusinessError(error, TechnicalMessage.TECNOLOGIA_NOT_FOUND);
                    assertThat(error).hasMessageEndingWith(": 98, 99");
                })
                .verify();
        verifyNoInteractions(capacidadPersistencePort);
    }

    @Test
    void registrarCapacidad_conServicioDeTecnologiasCaido_propagaElErrorYNoGuarda() {
        // Given
        TechnicalException servicioCaido = new TechnicalException(TechnicalMessage.TECNOLOGIA_SERVICE_ERROR);
        when(tecnologiaClientPort.findExistingIds(TECNOLOGIAS_VALIDAS)).thenReturn(Mono.error(servicioCaido));

        // When / Then
        StepVerifier.create(capacidadUseCase.registrarCapacidad(capacidadConTecnologias(TECNOLOGIAS_VALIDAS)))
                .expectErrorMatches(servicioCaido::equals)
                .verify();
        verifyNoInteractions(capacidadPersistencePort);
    }

    private void verificarFallaSinLlamarPuertos(Capacidad capacidad, TechnicalMessage esperado) {
        // When / Then
        StepVerifier.create(capacidadUseCase.registrarCapacidad(capacidad))
                .expectErrorSatisfies(error -> assertBusinessError(error, esperado))
                .verify();
        verifyNoInteractions(tecnologiaClientPort, capacidadPersistencePort);
    }

    private void simularTecnologiasExistentesYGuardadoExitoso() {
        when(tecnologiaClientPort.findExistingIds(anyList()))
                .thenAnswer(invocacion -> Mono.just(Set.copyOf(invocacion.<List<Long>>getArgument(0))));
        when(capacidadPersistencePort.save(any()))
                .thenAnswer(invocacion -> Mono.just(invocacion.<Capacidad>getArgument(0)
                        .toBuilder()
                        .id(ID_GENERADO)
                        .build()));
    }

    private static void assertBusinessError(Throwable error, TechnicalMessage esperado) {
        assertThat(error).isInstanceOf(BusinessException.class);
        assertThat(((BusinessException) error).getTechnicalMessage()).isEqualTo(esperado);
    }

    private static Capacidad capacidadConTecnologias(List<Long> tecnologiaIds) {
        return capacidad(NOMBRE_VALIDO, DESCRIPCION_VALIDA, tecnologiaIds);
    }

    private static Capacidad capacidad(String nombre, String descripcion, List<Long> tecnologiaIds) {
        return new Capacidad(null, nombre, descripcion, tecnologiaIds);
    }

    private static List<Long> idsConsecutivos(int cantidad) {
        return LongStream.rangeClosed(1, cantidad).boxed().toList();
    }

    private static String texto(int longitud) {
        return "a".repeat(longitud);
    }
}
