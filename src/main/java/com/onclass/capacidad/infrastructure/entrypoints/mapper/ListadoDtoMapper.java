package com.onclass.capacidad.infrastructure.entrypoints.mapper;

import com.onclass.capacidad.domain.enums.CampoOrden;
import com.onclass.capacidad.domain.enums.DireccionOrden;
import com.onclass.capacidad.domain.model.CapacidadDetalle;
import com.onclass.capacidad.domain.model.ConsultaCapacidades;
import com.onclass.capacidad.domain.model.Pagina;
import com.onclass.capacidad.domain.model.Tecnologia;
import com.onclass.capacidad.infrastructure.entrypoints.dto.CapacidadDetalleResponse;
import com.onclass.capacidad.infrastructure.entrypoints.dto.CapacidadPaginaResponse;
import com.onclass.capacidad.infrastructure.entrypoints.dto.ListadoParametros;
import com.onclass.capacidad.infrastructure.entrypoints.dto.TecnologiaResponse;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
public class ListadoDtoMapper {

    private static final Map<String, CampoOrden> CAMPOS_ORDEN = Map.of(
            ListadoParametros.SORT_BY_NOMBRE, CampoOrden.NOMBRE,
            ListadoParametros.SORT_BY_CANTIDAD_TECNOLOGIAS, CampoOrden.CANTIDAD_TECNOLOGIAS);
    private static final Map<String, DireccionOrden> DIRECCIONES = Map.of(
            ListadoParametros.DIRECTION_ASC, DireccionOrden.ASCENDENTE,
            ListadoParametros.DIRECTION_DESC, DireccionOrden.DESCENDENTE);

    /**
     * Los valores que no se reconocen quedan nulos; el dominio decide cómo rechazarlos.
     */
    public ConsultaCapacidades toConsulta(String page, String size, String sortBy, String direction) {
        return new ConsultaCapacidades(
                toEntero(page), toEntero(size), CAMPOS_ORDEN.get(sortBy), DIRECCIONES.get(direction));
    }

    public CapacidadPaginaResponse toResponse(Pagina<CapacidadDetalle> pagina) {
        return new CapacidadPaginaResponse(
                pagina.contenido().stream().map(ListadoDtoMapper::toDetalleResponse).toList(),
                pagina.numero(), pagina.tamanio(), pagina.totalElementos(), pagina.totalPaginas());
    }

    private static CapacidadDetalleResponse toDetalleResponse(CapacidadDetalle capacidad) {
        return new CapacidadDetalleResponse(
                capacidad.id(), capacidad.nombre(), capacidad.descripcion(),
                capacidad.tecnologias().stream().map(ListadoDtoMapper::toTecnologiaResponse).toList());
    }

    private static TecnologiaResponse toTecnologiaResponse(Tecnologia tecnologia) {
        return new TecnologiaResponse(tecnologia.id(), tecnologia.nombre());
    }

    private static Integer toEntero(String valor) {
        try {
            return Integer.valueOf(valor);
        } catch (NumberFormatException error) {
            return null;
        }
    }
}
