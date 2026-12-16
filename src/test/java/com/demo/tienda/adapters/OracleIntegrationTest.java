package com.demo.tienda.adapters;

import com.demo.tienda.domain.model.LineaPedido;
import com.demo.tienda.domain.model.Pedido;
import com.demo.tienda.domain.ports.out.PedidoRepository;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.oracle.OracleContainer;

/**
 * Base de las pruebas de integración: levanta un único Oracle Free (Testcontainers) compartido
 * por todas las clases *IT, aplica Flyway (V1..V5) al arrancar el contexto y deja la base en un
 * estado conocido antes de cada prueba.
 *
 * <p>Estado conocido: sin pedidos, líneas ni alertas, y todo el STOCK en 100 unidades con
 * mínimo 10. Productos y tiendas de la semilla (V3) no se modifican, por lo que la caché
 * "catalogo" no necesita limpiarse.
 */
@SpringBootTest
public abstract class OracleIntegrationTest {

    // Misma imagen que docker-compose.yml: local, CI y pruebas usan el mismo Oracle.
    private static final OracleContainer ORACLE = new OracleContainer("gvenzl/oracle-free:23-slim");

    static {
        // Contenedor singleton: se arranca una vez y Ryuk lo elimina al terminar la JVM.
        ORACLE.start();
    }

    protected static final String TIENDA_CENTRO = "Tienda Centro";
    protected static final String TIENDA_NORTE = "Tienda Norte";
    protected static final int STOCK_INICIAL = 100;
    protected static final int STOCK_MINIMO = 10;

    @Autowired
    protected JdbcTemplate jdbc;

    @Autowired
    protected PedidoRepository pedidoRepository;

    @DynamicPropertySource
    static void propiedadesDeBaseDeDatos(DynamicPropertyRegistry registro) {
        registro.add("spring.datasource.url", ORACLE::getJdbcUrl);
        registro.add("spring.datasource.username", ORACLE::getUsername);
        registro.add("spring.datasource.password", ORACLE::getPassword);
    }

    @BeforeEach
    void dejarBaseEnEstadoConocido() {
        jdbc.update("DELETE FROM ALERTA_STOCK");
        jdbc.update("DELETE FROM LINEA_PEDIDO");
        jdbc.update("DELETE FROM PEDIDO");
        jdbc.update("UPDATE STOCK SET CANTIDAD = ?, STOCK_MINIMO = ?", STOCK_INICIAL, STOCK_MINIMO);
    }

    protected Long idTienda(String nombre) {
        return jdbc.queryForObject("SELECT ID FROM TIENDA WHERE NOMBRE = ?", Long.class, nombre);
    }

    protected Long idProducto(String sku) {
        return jdbc.queryForObject("SELECT ID FROM PRODUCTO WHERE SKU = ?", Long.class, sku);
    }

    protected BigDecimal precioProducto(String sku) {
        return jdbc.queryForObject("SELECT PRECIO FROM PRODUCTO WHERE SKU = ?", BigDecimal.class, sku);
    }

    protected void fijarStock(String sku, Long tiendaId, int cantidad, int minimo) {
        jdbc.update("UPDATE STOCK SET CANTIDAD = ?, STOCK_MINIMO = ? WHERE PRODUCTO_ID = ? AND TIENDA_ID = ?",
                cantidad, minimo, idProducto(sku), tiendaId);
    }

    protected int stockActual(String sku, Long tiendaId) {
        return jdbc.queryForObject("SELECT CANTIDAD FROM STOCK WHERE PRODUCTO_ID = ? AND TIENDA_ID = ?",
                Integer.class, idProducto(sku), tiendaId);
    }

    protected int alertasAbiertas() {
        return jdbc.queryForObject("SELECT COUNT(*) FROM ALERTA_STOCK WHERE ATENDIDA = 'N'", Integer.class);
    }

    protected String estadoEnBase(Long pedidoId) {
        return jdbc.queryForObject("SELECT ESTADO FROM PEDIDO WHERE ID = ?", String.class, pedidoId);
    }

    /** Crea y persiste un pedido CREADO con una línea por cada SKU (precio actual del catálogo). */
    protected Pedido crearPedido(Long tiendaId, Map<String, Integer> cantidadesPorSku) {
        List<LineaPedido> lineas = new ArrayList<>();
        new LinkedHashMap<>(cantidadesPorSku).forEach((sku, cantidad) ->
                lineas.add(new LineaPedido(idProducto(sku), cantidad, precioProducto(sku))));
        return pedidoRepository.guardar(Pedido.nuevo(tiendaId, lineas));
    }
}
