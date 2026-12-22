package com.onclass.capacidad.infrastructure.entrypoints.mapper;

import com.onclass.capacidad.domain.enums.CampoOrden;
import com.onclass.capacidad.domain.enums.DireccionOrden;
import com.onclass.capacidad.domain.model.CapacidadDetalle;
import com.onclass.capacidad.domain.model.ConsultaCapacidades;
import com.onclass.capacidad.domain.model.Pagina;
import com.onclass.capacidad.domain.model.Tecnologia;
import com.onclass.capacidad.infrastructure.entrypoints.dto.CapacidadDetalleResponse;
import com.onclass.capacidad.infrastructure.entrypoints.dto.CapacidadPaginaResponse;
import com.onclass.capacidad.infrastructure.entrypoints.dto.CapacidadResumenResponse;
import com.onclass.capacidad.infrastructure.entrypoints.dto.ListadoParametros;
import com.onclass.capacidad.infrastructure.entrypoints.dto.TecnologiaResponse;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Stream;

@Component
public class ListadoDtoMapper {

    private static final String SEPARADOR_IDS = ",";
    private static final int CONSERVAR_VALORES_VACIOS = -1;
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
                toNumero(page, Integer::valueOf), toNumero(size, Integer::valueOf),
                CAMPOS_ORDEN.get(sortBy), DIRECCIONES.get(direction));
    }

    public CapacidadPaginaResponse toResponse(Pagina<CapacidadDetalle> pagina) {
        return new CapacidadPaginaResponse(
                pagina.contenido().stream().map(ListadoDtoMapper::toDetalleResponse).toList(),
                pagina.numero(), pagina.tamanio(), pagina.totalElementos(), pagina.totalPaginas());
    }

    /**
     * Convierte "1,2,3" en ids. Los que no son numéricos quedan nulos; el dominio decide cómo rechazarlos.
     */
    public List<Long> toIds(String ids) {
        return Stream.of(ids.split(SEPARADOR_IDS, CONSERVAR_VALORES_VACIOS))
                .map(id -> toNumero(id, Long::valueOf))
                .toList();
    }

    public List<CapacidadResumenResponse> toResumenResponse(List<CapacidadDetalle> capacidades) {
        return capacidades.stream()
                .map(capacidad -> new CapacidadResumenResponse(
                        capacidad.id(), capacidad.nombre(), toTecnologiasResponse(capacidad.tecnologias())))
                .toList();
    }

    private static CapacidadDetalleResponse toDetalleResponse(CapacidadDetalle capacidad) {
        return new CapacidadDetalleResponse(
                capacidad.id(), capacidad.nombre(), capacidad.descripcion(),
                toTecnologiasResponse(capacidad.tecnologias()));
    }

    private static List<TecnologiaResponse> toTecnologiasResponse(List<Tecnologia> tecnologias) {
        return tecnologias.stream()
                .map(tecnologia -> new TecnologiaResponse(tecnologia.id(), tecnologia.nombre()))
                .toList();
    }

    private static <T extends Number> T toNumero(String valor, Function<String, T> conversor) {
        try {
            return conversor.apply(valor);
        } catch (NumberFormatException error) {
            return null;
        }
    }
}
