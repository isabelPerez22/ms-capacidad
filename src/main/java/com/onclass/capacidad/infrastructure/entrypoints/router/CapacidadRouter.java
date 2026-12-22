package com.onclass.capacidad.infrastructure.entrypoints.router;

import com.onclass.capacidad.domain.model.Capacidad;
import com.onclass.capacidad.domain.model.ConsultaCapacidades;
import com.onclass.capacidad.infrastructure.entrypoints.dto.CapacidadPaginaResponse;
import com.onclass.capacidad.infrastructure.entrypoints.dto.CapacidadRequest;
import com.onclass.capacidad.infrastructure.entrypoints.dto.CapacidadResponse;
import com.onclass.capacidad.infrastructure.entrypoints.dto.CapacidadResumenResponse;
import com.onclass.capacidad.infrastructure.entrypoints.dto.ErrorResponse;
import com.onclass.capacidad.infrastructure.entrypoints.dto.ListadoParametros;
import com.onclass.capacidad.infrastructure.entrypoints.handler.CapacidadHandler;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.Explode;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.media.ArraySchema;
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
    public static final String CAPACIDADES_DETALLE_PATH = CAPACIDADES_PATH + "/detalle";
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
                            })),
            @RouterOperation(
                    path = CAPACIDADES_PATH,
                    method = RequestMethod.GET,
                    produces = MediaType.APPLICATION_JSON_VALUE,
                    beanClass = CapacidadHandler.class,
                    beanMethod = "listarCapacidades",
                    operation = @Operation(
                            operationId = "listarCapacidades",
                            summary = "Listar capacidades",
                            description = "Retorna una página de capacidades con el id y el nombre de sus tecnologías. "
                                    + "Los empates se ordenan por id. Una página sin resultados responde content vacío.",
                            tags = {TAG_CAPACIDADES},
                            parameters = {
                                    @Parameter(name = ListadoParametros.PAGE, in = ParameterIn.QUERY,
                                            description = "Número de página, desde 0",
                                            schema = @Schema(type = "integer", minimum = "" + ConsultaCapacidades.PAGINA_MINIMA,
                                                    defaultValue = ListadoParametros.PAGE_POR_DEFECTO)),
                                    @Parameter(name = ListadoParametros.SIZE, in = ParameterIn.QUERY,
                                            description = "Cantidad de capacidades por página",
                                            schema = @Schema(type = "integer", minimum = "" + ConsultaCapacidades.TAMANIO_MINIMO,
                                                    maximum = "" + ConsultaCapacidades.TAMANIO_MAXIMO,
                                                    defaultValue = ListadoParametros.SIZE_POR_DEFECTO)),
                                    @Parameter(name = ListadoParametros.SORT_BY, in = ParameterIn.QUERY,
                                            description = "Campo de orden",
                                            schema = @Schema(type = "string",
                                                    allowableValues = {ListadoParametros.SORT_BY_NOMBRE,
                                                            ListadoParametros.SORT_BY_CANTIDAD_TECNOLOGIAS},
                                                    defaultValue = ListadoParametros.SORT_BY_POR_DEFECTO)),
                                    @Parameter(name = ListadoParametros.DIRECTION, in = ParameterIn.QUERY,
                                            description = "Sentido del orden",
                                            schema = @Schema(type = "string",
                                                    allowableValues = {ListadoParametros.DIRECTION_ASC,
                                                            ListadoParametros.DIRECTION_DESC},
                                                    defaultValue = ListadoParametros.DIRECTION_POR_DEFECTO))
                            },
                            responses = {
                                    @ApiResponse(responseCode = "200", description = "Página de capacidades",
                                            content = @Content(schema = @Schema(implementation = CapacidadPaginaResponse.class))),
                                    @ApiResponse(responseCode = "400", description = "Parámetros de página u orden inválidos",
                                            content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
                                    @ApiResponse(responseCode = "500", description = "Error interno",
                                            content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
                                    @ApiResponse(responseCode = "503", description = "ms-tecnologia no responde",
                                            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
                            })),
            @RouterOperation(
                    path = CAPACIDADES_DETALLE_PATH,
                    method = RequestMethod.GET,
                    produces = MediaType.APPLICATION_JSON_VALUE,
                    beanClass = CapacidadHandler.class,
                    beanMethod = "consultarCapacidadesPorIds",
                    operation = @Operation(
                            operationId = "consultarCapacidadesPorIds",
                            summary = "Consultar capacidades por ids",
                            description = "Retorna id, nombre y tecnologías de las capacidades encontradas. "
                                    + "Los ids que no existen se omiten; si no hay ninguna, la lista es vacía.",
                            tags = {TAG_CAPACIDADES},
                            parameters = @Parameter(
                                    name = CapacidadHandler.PARAMETRO_IDS,
                                    in = ParameterIn.QUERY,
                                    required = true,
                                    description = "Ids separados por comas",
                                    example = "1,2",
                                    explode = Explode.FALSE,
                                    array = @ArraySchema(schema = @Schema(type = "integer", format = "int64"))),
                            responses = {
                                    @ApiResponse(responseCode = "200", description = "Capacidades encontradas",
                                            content = @Content(array = @ArraySchema(
                                                    schema = @Schema(implementation = CapacidadResumenResponse.class)))),
                                    @ApiResponse(responseCode = "400", description = "Parámetro ids ausente, vacío o no numérico",
                                            content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
                                    @ApiResponse(responseCode = "500", description = "Error interno",
                                            content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
                                    @ApiResponse(responseCode = "503", description = "ms-tecnologia no responde",
                                            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
                            })),
            @RouterOperation(
                    path = CAPACIDADES_PATH,
                    method = RequestMethod.DELETE,
                    produces = MediaType.APPLICATION_JSON_VALUE,
                    beanClass = CapacidadHandler.class,
                    beanMethod = "eliminarCapacidadesPorIds",
                    operation = @Operation(
                            operationId = "eliminarCapacidadesPorIds",
                            summary = "Eliminar capacidades por ids (uso interno)",
                            description = "Uso interno de ms-bootcamp. Elimina las capacidades y las tecnologías que solo "
                                    + "ellas usaban; si ms-tecnologia falla, no se elimina nada. "
                                    + "Es idempotente: los ids que no existen se ignoran.",
                            tags = {TAG_CAPACIDADES},
                            parameters = @Parameter(
                                    name = CapacidadHandler.PARAMETRO_IDS,
                                    in = ParameterIn.QUERY,
                                    required = true,
                                    description = "Ids separados por comas",
                                    example = "1,2",
                                    explode = Explode.FALSE,
                                    array = @ArraySchema(schema = @Schema(type = "integer", format = "int64"))),
                            responses = {
                                    @ApiResponse(responseCode = "204", description = "Capacidades eliminadas o inexistentes",
                                            content = @Content),
                                    @ApiResponse(responseCode = "400", description = "Parámetro ids ausente, vacío o no numérico",
                                            content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
                                    @ApiResponse(responseCode = "500", description = "Error interno",
                                            content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
                                    @ApiResponse(responseCode = "503",
                                            description = "ms-tecnologia falló o no respondió a tiempo; no se eliminó nada",
                                            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
                            }))
    })
    public RouterFunction<ServerResponse> capacidadRoutes(CapacidadHandler capacidadHandler) {
        return RouterFunctions.route()
                .POST(CAPACIDADES_PATH, capacidadHandler::registrarCapacidad)
                .GET(CAPACIDADES_PATH, capacidadHandler::listarCapacidades)
                .GET(CAPACIDADES_DETALLE_PATH, capacidadHandler::consultarCapacidadesPorIds)
                .DELETE(CAPACIDADES_PATH, capacidadHandler::eliminarCapacidadesPorIds)
                .build();
    }
}
