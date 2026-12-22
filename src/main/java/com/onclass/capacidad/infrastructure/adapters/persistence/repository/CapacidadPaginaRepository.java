package com.onclass.capacidad.infrastructure.adapters.persistence.repository;

import com.onclass.capacidad.domain.enums.CampoOrden;
import com.onclass.capacidad.domain.enums.DireccionOrden;
import com.onclass.capacidad.domain.model.ConsultaCapacidades;
import com.onclass.capacidad.infrastructure.adapters.persistence.entity.CapacidadEntity;
import lombok.RequiredArgsConstructor;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Flux;

/**
 * Consulta con ORDER BY variable, que un repositorio declarativo no permite.
 * El orden solo sale de fragmentos fijos; los demás valores se enlazan como parámetros.
 */
@Repository
@RequiredArgsConstructor
public class CapacidadPaginaRepository {

    private static final String PARAMETRO_LIMITE = "limite";
    private static final String PARAMETRO_DESPLAZAMIENTO = "desplazamiento";
    private static final String CONSULTA_PAGINA = """
            SELECT c.id, c.nombre, c.descripcion
            FROM capacidades c
            LEFT JOIN capacidad_tecnologia ct ON ct.capacidad_id = c.id
            GROUP BY c.id, c.nombre, c.descripcion
            ORDER BY %s %s, c.id ASC
            LIMIT :limite OFFSET :desplazamiento
            """;

    private final DatabaseClient databaseClient;

    public Flux<CapacidadEntity> findPage(ConsultaCapacidades consulta) {
        String sql = CONSULTA_PAGINA.formatted(aColumna(consulta.campoOrden()), aSentido(consulta.direccion()));
        return databaseClient.sql(sql)
                .bind(PARAMETRO_LIMITE, consulta.tamanio())
                .bind(PARAMETRO_DESPLAZAMIENTO, consulta.desplazamiento())
                .mapProperties(CapacidadEntity.class)
                .all();
    }

    private static String aColumna(CampoOrden campoOrden) {
        return switch (campoOrden) {
            case NOMBRE -> "c.nombre";
            case CANTIDAD_TECNOLOGIAS -> "COUNT(ct.tecnologia_id)";
        };
    }

    private static String aSentido(DireccionOrden direccion) {
        return switch (direccion) {
            case ASCENDENTE -> "ASC";
            case DESCENDENTE -> "DESC";
        };
    }
}
