package com.onclass.capacidad.domain.exception;

import com.onclass.capacidad.domain.enums.TechnicalMessage;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import static org.assertj.core.api.Assertions.assertThat;

class BusinessExceptionTest {

    @Test
    void exponeElTechnicalMessageYUsaSuMensaje() {
        TechnicalMessage expected = TechnicalMessage.CAPACIDAD_ALREADY_EXISTS;

        StepVerifier.create(Mono.error(new BusinessException(expected)))
                .expectErrorSatisfies(error -> {
                    assertThat(error).isInstanceOf(BusinessException.class)
                            .hasMessage(expected.getMessage());
                    assertThat(((BusinessException) error).getTechnicalMessage()).isEqualTo(expected);
                })
                .verify();
    }
}
