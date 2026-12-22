package com.onclass.capacidad.infrastructure.entrypoints.handler;

import com.onclass.capacidad.domain.enums.TechnicalMessage;
import com.onclass.capacidad.domain.exception.BusinessException;
import com.onclass.capacidad.domain.exception.TechnicalException;
import com.onclass.capacidad.infrastructure.entrypoints.dto.ErrorResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.http.MediaType;
import org.springframework.web.reactive.function.server.EntityResponse;
import org.springframework.web.server.ServerWebInputException;
import org.springframework.web.server.UnsupportedMediaTypeStatusException;
import reactor.test.StepVerifier;

import static org.assertj.core.api.Assertions.assertThat;

@ExtendWith(OutputCaptureExtension.class)
class ErrorHandlerUtilTest {

    private final ErrorHandlerUtil errorHandlerUtil = new ErrorHandlerUtil();

    @Test
    void businessExceptionUsaStatusYCodeDeSuTechnicalMessage() {
        verifyResponse(new BusinessException(TechnicalMessage.CAPACIDAD_ALREADY_EXISTS),
                409, "CAP-409", "La capacidad ya existe");
    }

    @Test
    void technicalExceptionUsaStatusYCodeDeSuTechnicalMessage() {
        verifyResponse(new TechnicalException(TechnicalMessage.TECNOLOGIA_SERVICE_ERROR),
                503, "CAP-503", "Error al comunicarse con el servicio de tecnología");
    }

    @Test
    void businessExceptionConDetalleLoIncluyeEnElMensaje() {
        verifyResponse(new BusinessException(TechnicalMessage.TECNOLOGIA_NOT_FOUND, "98, 99"),
                404, "CAP-404-1", "Una o más tecnologías no existen: 98, 99");
    }

    @Test
    void cuerpoIlegibleResponde400ConSolicitudInvalida() {
        verifyResponse(new ServerWebInputException("JSON malformado"),
                400, "CAP-400", "La solicitud no es válida");
    }

    @Test
    void mediaTypeNoSoportadoResponde400ConSolicitudInvalida() {
        verifyResponse(new UnsupportedMediaTypeStatusException("text/plain"),
                400, "CAP-400", "La solicitud no es válida");
    }

    @Test
    void excepcionNoControladaResponde500YSeLogueaConStacktrace(CapturedOutput output) {
        verifyResponse(new IllegalStateException("detalle interno"),
                500, "CAP-500", "Error interno del servicio");

        assertThat(output.getAll())
                .contains("java.lang.IllegalStateException: detalle interno")
                .contains("at " + ErrorHandlerUtilTest.class.getName());
    }

    private void verifyResponse(Throwable error, int status, String code, String message) {
        StepVerifier.create(errorHandlerUtil.handleError(error))
                .assertNext(response -> {
                    assertThat(response.statusCode().value()).isEqualTo(status);
                    assertThat(response.headers().getContentType()).isEqualTo(MediaType.APPLICATION_JSON);
                    ErrorResponse body = (ErrorResponse) ((EntityResponse<?>) response).entity();
                    assertThat(body.code()).isEqualTo(code);
                    assertThat(body.message()).isEqualTo(message);
                    assertThat(body.timestamp()).isNotNull();
                })
                .verifyComplete();
    }
}
