package com.onclass.capacidad.infrastructure.entrypoints.router;

import org.springframework.context.annotation.Configuration;

/**
 * Rutas funcionales del microservicio.
 *
 * <p>Aún no hay endpoints. Ejemplo de cómo documentar una ruta funcional en Swagger
 * con {@code @RouterOperations}/{@code @RouterOperation} (springdoc enlaza cada ruta
 * con el método del handler mediante {@code beanClass} y {@code beanMethod}):
 *
 * <pre>{@code
 * @Bean
 * @RouterOperations({
 *     @RouterOperation(
 *         path = "/ruta",
 *         method = RequestMethod.POST,
 *         beanClass = CapacidadHandler.class,
 *         beanMethod = "metodoDelHandler",
 *         operation = @Operation(
 *             operationId = "metodoDelHandler",
 *             summary = "Descripción breve de la operación"))
 * })
 * public RouterFunction<ServerResponse> capacidadRoutes(CapacidadHandler handler) {
 *     return RouterFunctions.route()
 *             .POST("/ruta", handler::metodoDelHandler)
 *             .build();
 * }
 * }</pre>
 *
 * <p>Imports: {@code org.springdoc.core.annotations.RouterOperation(s)},
 * {@code io.swagger.v3.oas.annotations.Operation},
 * {@code org.springframework.web.bind.annotation.RequestMethod},
 * {@code org.springframework.web.reactive.function.server.*}.
 */
@Configuration
public class CapacidadRouter {
}
