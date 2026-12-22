package com.onclass.capacidad.infrastructure.adapters.persistence.adapter;

import com.onclass.capacidad.domain.enums.TechnicalMessage;
import com.onclass.capacidad.domain.exception.TechnicalException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.transaction.CannotCreateTransactionException;
import org.springframework.transaction.reactive.TransactionalOperator;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TransaccionAdapterTest {

    @Mock
    private TransactionalOperator transactionalOperator;

    @InjectMocks
    private TransaccionAdapter adapter;

    @Test
    void ejecutar_conOperacionExitosa_retornaElResultadoDeLaTransaccion() {
        // Given
        Mono<String> operacion = Mono.just("original");
        when(transactionalOperator.transactional(operacion)).thenReturn(Mono.just("transaccional"));

        // When / Then
        StepVerifier.create(adapter.ejecutar(operacion))
                .expectNext("transaccional")
                .verifyComplete();
    }

    @Test
    void ejecutar_cuandoFallaLaOperacion_propagaElMismoError() {
        // Given
        TechnicalException servicioCaido = new TechnicalException(TechnicalMessage.TECNOLOGIA_SERVICE_ERROR);
        Mono<Void> operacion = Mono.error(servicioCaido);
        when(transactionalOperator.transactional(operacion)).thenReturn(operacion);

        // When / Then
        StepVerifier.create(adapter.ejecutar(operacion))
                .expectErrorMatches(servicioCaido::equals)
                .verify();
    }

    @Test
    void ejecutar_cuandoFallaLaTransaccion_convierteElErrorEnTechnicalException() {
        // Given
        Mono<Void> operacion = Mono.empty();
        when(transactionalOperator.transactional(operacion))
                .thenReturn(Mono.error(new CannotCreateTransactionException("sin conexión")));

        // When / Then
        StepVerifier.create(adapter.ejecutar(operacion))
                .expectErrorSatisfies(error -> {
                    assertThat(error).isInstanceOf(TechnicalException.class);
                    assertThat(((TechnicalException) error).getTechnicalMessage())
                            .isEqualTo(TechnicalMessage.INTERNAL_ERROR);
                })
                .verify();
    }
}
