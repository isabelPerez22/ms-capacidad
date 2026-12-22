package com.onclass.capacidad.infrastructure.entrypoints.mapper;

import com.onclass.capacidad.domain.enums.CampoOrden;
import com.onclass.capacidad.domain.enums.DireccionOrden;
import com.onclass.capacidad.domain.model.ConsultaCapacidades;
import com.onclass.capacidad.infrastructure.entrypoints.dto.ListadoParametros;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

class ListadoDtoMapperTest {

    private final ListadoDtoMapper mapper = new ListadoDtoMapper();

    @Test
    void toConsulta_conValoresPorDefecto_pideLaPrimeraPaginaDeDiezPorNombreAscendente() {
        // When
        ConsultaCapacidades consulta = mapper.toConsulta(
                ListadoParametros.PAGE_POR_DEFECTO, ListadoParametros.SIZE_POR_DEFECTO,
                ListadoParametros.SORT_BY_POR_DEFECTO, ListadoParametros.DIRECTION_POR_DEFECTO);

        // Then
        assertThat(consulta).isEqualTo(
                new ConsultaCapacidades(0, 10, CampoOrden.NOMBRE, DireccionOrden.ASCENDENTE));
    }

    @ParameterizedTest
    @CsvSource({"nombre, asc, NOMBRE, ASCENDENTE", "cantidadTecnologias, desc, CANTIDAD_TECNOLOGIAS, DESCENDENTE"})
    void toConsulta_conOrdenPermitido_loTraduceAlDominio(
            String sortBy, String direction, CampoOrden campoOrden, DireccionOrden direccion) {
        assertThat(mapper.toConsulta("0", "10", sortBy, direction))
                .isEqualTo(new ConsultaCapacidades(0, 10, campoOrden, direccion));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "abc", "1.5", "2147483648"})
    void toConsulta_conNumerosIlegibles_losDejaNulos(String valor) {
        assertThat(mapper.toConsulta(valor, valor, "nombre", "asc"))
                .isEqualTo(new ConsultaCapacidades(null, null, CampoOrden.NOMBRE, DireccionOrden.ASCENDENTE));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "NOMBRE", "otro"})
    void toConsulta_conOrdenNoPermitido_loDejaNulo(String valor) {
        assertThat(mapper.toConsulta("0", "10", valor, valor))
                .isEqualTo(new ConsultaCapacidades(0, 10, null, null));
    }

    @Test
    void toIds_conNumerosSeparadosPorComas_losConvierteEnOrden() {
        assertThat(mapper.toIds("3,1,2")).containsExactly(3L, 1L, 2L);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "abc", "1,", "1,abc", "1;2"})
    void toIds_conAlgunValorNoNumerico_loDejaNulo(String ids) {
        assertThat(mapper.toIds(ids)).containsNull();
    }
}
