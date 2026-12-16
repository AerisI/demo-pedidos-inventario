package com.demo.tienda.domain.model;

import static com.demo.tienda.domain.model.EstadoPedido.CANCELADO;
import static com.demo.tienda.domain.model.EstadoPedido.CONFIRMADO;
import static com.demo.tienda.domain.model.EstadoPedido.CREADO;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

@DisplayName("EstadoPedido")
class EstadoPedidoTest {

    static Stream<Arguments> combinaciones() {
        return Stream.of(
                Arguments.of(CREADO, CREADO, false),
                Arguments.of(CREADO, CONFIRMADO, true),
                Arguments.of(CREADO, CANCELADO, true),
                Arguments.of(CONFIRMADO, CREADO, false),
                Arguments.of(CONFIRMADO, CONFIRMADO, false),
                Arguments.of(CONFIRMADO, CANCELADO, true),
                Arguments.of(CANCELADO, CREADO, false),
                Arguments.of(CANCELADO, CONFIRMADO, false),
                Arguments.of(CANCELADO, CANCELADO, false));
    }

    @ParameterizedTest(name = "{0} -> {1} permitido: {2}")
    @MethodSource("combinaciones")
    @DisplayName("puedeTransicionarA responde según la tabla de transiciones para todas las combinaciones")
    void puedeTransicionarASegunTablaDeTransiciones(EstadoPedido origen, EstadoPedido destino,
                                                    boolean esperado) {
        assertThat(origen.puedeTransicionarA(destino)).isEqualTo(esperado);
    }
}
