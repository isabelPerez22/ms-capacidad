package com.onclass.capacidad.infrastructure.entrypoints.router;

import com.onclass.capacidad.domain.model.Capacidad;
import com.onclass.capacidad.infrastructure.entrypoints.dto.CapacidadRequest;
import com.onclass.capacidad.infrastructure.entrypoints.dto.CapacidadResponse;
import com.onclass.capacidad.infrastructure.entrypoints.dto.ErrorResponse;
import com.onclass.capacidad.infrastructure.entrypoints.handler.CapacidadHandler;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.parameters.RequestBody;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import org.springdoc.core.annotations.RouterOperation;
import org.springdoc.core.annotations.RouterOperations;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.reactive.function.server.RouterFunction;
import org.springframework.web.reactive.function.server.RouterFunctions;
import org.springframework.web.reactive.function.server.ServerResponse;

/**
 * Rutas funcionales del microservicio. Cada ruta necesita su @RouterOperation para aparecer en Swagger.
 */
@Configuration
public class CapacidadRouter {

    public static final String CAPACIDADES_PATH = "/api/capacidades";
    private static final String TAG_CAPACIDADES = "Capacidades";

    @Bean
    @RouterOperations({
            @RouterOperation(
                    path = CAPACIDADES_PATH,
                    method = RequestMethod.POST,
                    produces = MediaType.APPLICATION_JSON_VALUE,
                    beanClass = CapacidadHandler.class,
                    beanMethod = "registrarCapacidad",
                    operation = @Operation(
                            operationId = "registrarCapacidad",
                            summary = "Registrar una capacidad",
                            description = "Registra una capacidad con entre " + Capacidad.MINIMO_TECNOLOGIAS + " y "
                                    + Capacidad.MAXIMO_TECNOLOGIAS + " tecnologías existentes y sin repetir.",
                            tags = {TAG_CAPACIDADES},
                            requestBody = @RequestBody(
                                    required = true,
                                    content = @Content(
                                            mediaType = MediaType.APPLICATION_JSON_VALUE,
                                            schema = @Schema(implementation = CapacidadRequest.class))),
                            responses = {
                                    @ApiResponse(responseCode = "201", description = "Capacidad registrada",
                                            content = @Content(schema = @Schema(implementation = CapacidadResponse.class))),
                                    @ApiResponse(responseCode = "400", description = "Solicitud inválida",
                                            content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
                                    @ApiResponse(responseCode = "404",
                                            description = "Alguna tecnología no existe; el mensaje indica cuáles",
                                            content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
                                    @ApiResponse(responseCode = "500", description = "Error interno",
                                            content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
                                    @ApiResponse(responseCode = "503", description = "ms-tecnologia no responde",
                                            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
                            }))
    })
    public RouterFunction<ServerResponse> capacidadRoutes(CapacidadHandler capacidadHandler) {
        return RouterFunctions.route()
                .POST(CAPACIDADES_PATH, capacidadHandler::registrarCapacidad)
                .build();
    }
}
