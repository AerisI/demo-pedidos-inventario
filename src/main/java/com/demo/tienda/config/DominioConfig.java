package com.demo.tienda.config;

import com.demo.tienda.domain.ports.in.ConsultarInventarioUseCase;
import com.demo.tienda.domain.ports.in.GestionarPedidosUseCase;
import com.demo.tienda.domain.ports.in.ReabastecerUseCase;
import com.demo.tienda.domain.ports.out.CatalogoRepository;
import com.demo.tienda.domain.ports.out.InventarioPort;
import com.demo.tienda.domain.ports.out.PedidoRepository;
import com.demo.tienda.domain.ports.out.ProcesamientoPedidoPort;
import com.demo.tienda.domain.ports.out.ProveedorPort;
import com.demo.tienda.domain.service.ConsultaInventarioService;
import com.demo.tienda.domain.service.GestionPedidosService;
import com.demo.tienda.domain.service.ReabastecimientoService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Composition root: único lugar donde se instancian los servicios de dominio (Java puro)
 * y se les inyectan los puertos de salida. Se registra un solo bean por puerto de entrada;
 * las escrituras se envuelven en transacción sin anotar el dominio.
 */
@Configuration
public class DominioConfig {

    @Bean
    public TransactionTemplate transactionTemplate(PlatformTransactionManager gestorTransacciones) {
        return new TransactionTemplate(gestorTransacciones);
    }

    @Bean
    public GestionarPedidosUseCase gestionarPedidosUseCase(PedidoRepository pedidos,
                                                           CatalogoRepository catalogo,
                                                           ProcesamientoPedidoPort procesamiento,
                                                           TransactionTemplate transaccion) {
        return new TransaccionalGestionarPedidos(
                new GestionPedidosService(pedidos, catalogo, procesamiento), transaccion);
    }

    @Bean
    public ConsultarInventarioUseCase consultarInventarioUseCase(InventarioPort inventario,
                                                                 CatalogoRepository catalogo) {
        return new ConsultaInventarioService(inventario, catalogo);
    }

    @Bean
    public ReabastecerUseCase reabastecerUseCase(CatalogoRepository catalogo,
                                                 ProveedorPort proveedor,
                                                 InventarioPort inventario,
                                                 TransactionTemplate transaccion) {
        return new TransaccionalReabastecer(
                new ReabastecimientoService(catalogo, proveedor, inventario), transaccion);
    }
}
