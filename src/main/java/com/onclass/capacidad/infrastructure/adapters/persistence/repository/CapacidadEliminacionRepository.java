package com.onclass.capacidad.infrastructure.adapters.persistence.repository;

import lombok.RequiredArgsConstructor;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.List;

/**
 * Sentencias para eliminar capacidades en bloque. Las listas de ids no pueden estar vacías.
 */
@Repository
@RequiredArgsConstructor
public class CapacidadEliminacionRepository {

    private static final String PARAMETRO_IDS = "ids";
    private static final String CONSULTA_HUERFANAS = """
            SELECT DISTINCT ct.tecnologia_id
            FROM capacidad_tecnologia ct
            WHERE ct.capacidad_id IN (:ids)
              AND NOT EXISTS (
                SELECT 1
                FROM capacidad_tecnologia otra
                WHERE otra.tecnologia_id = ct.tecnologia_id
                  AND otra.capacidad_id NOT IN (:ids))
            ORDER BY ct.tecnologia_id
            """;
    private static final String BORRAR_ASOCIACIONES = "DELETE FROM capacidad_tecnologia WHERE capacidad_id IN (:ids)";
    private static final String BORRAR_CAPACIDADES = "DELETE FROM capacidades WHERE id IN (:ids)";

    private final DatabaseClient databaseClient;

    public Flux<Long> findTecnologiaIdsHuerfanas(List<Long> capacidadIds) {
        return databaseClient.sql(CONSULTA_HUERFANAS)
                .bind(PARAMETRO_IDS, capacidadIds)
                .mapValue(Long.class)
                .all();
    }

    /** Primero las asociaciones, porque tienen una FK hacia capacidades. */
    public Mono<Void> deleteAllByIds(List<Long> ids) {
        return borrar(BORRAR_ASOCIACIONES, ids)
                .then(borrar(BORRAR_CAPACIDADES, ids));
    }

    private Mono<Void> borrar(String sql, List<Long> ids) {
        return databaseClient.sql(sql)
                .bind(PARAMETRO_IDS, ids)
                .then();
    }
}
