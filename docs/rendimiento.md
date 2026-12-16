# Rendimiento

Este documento explica las optimizaciones aplicadas y cómo medirlas. **Todavía no se ha tomado ninguna medición**: no hay cifras en este documento porque no se ha podido ejecutar la aplicación contra Oracle (Docker no estaba disponible en la máquina de desarrollo). La sección "Mediciones" es una plantilla para completar con datos reales.

## 1. Índices (`V2__indices.sql`)

Archivo: `src/main/resources/db/migration/V2__indices.sql`.

| Índice | Columnas | Consulta que acelera |
|---|---|---|
| `IDX_PEDIDO_TIENDA_ESTADO_FECHA` | `PEDIDO (TIENDA_ID, ESTADO, CREADO_EN)` | Listado de pedidos de una tienda, filtrado por estado y ordenado o acotado por fecha de creación (por ejemplo, pedidos `CREADO` de una tienda en el último mes). |
| `IDX_LINEA_PEDIDO_PEDIDO` | `LINEA_PEDIDO (PEDIDO_ID)` | Carga de las líneas de un pedido: detalle, cálculo del total y descuento de stock al confirmar (`PKG_PEDIDOS`). |
| `IDX_ALERTA_ATENDIDA_TIENDA` | `ALERTA_STOCK (ATENDIDA, TIENDA_ID)` | Alertas pendientes (`ATENDIDA = 'N'`), globales o de una tienda. |

Notas: la clave primaria de `STOCK` y las claves de `PEDIDO`/`LINEA_PEDIDO` ya tienen su índice implícito; los índices anteriores cubren los filtros que no son por clave primaria.

### Cómo obtener el plan de ejecución

Con una conexión SQL al esquema de la aplicación (por ejemplo `sqlplus` o SQL Developer):

```sql
EXPLAIN PLAN FOR
SELECT * FROM PEDIDO
 WHERE TIENDA_ID = 1 AND ESTADO = 'CREADO'
 ORDER BY CREADO_EN DESC;

SELECT * FROM TABLE(DBMS_XPLAN.DISPLAY);
```

Qué buscar: una operación `INDEX RANGE SCAN` sobre `IDX_PEDIDO_TIENDA_ESTADO_FECHA` en lugar de `TABLE ACCESS FULL`. Repetir con:

```sql
EXPLAIN PLAN FOR SELECT * FROM LINEA_PEDIDO WHERE PEDIDO_ID = 1;
SELECT * FROM TABLE(DBMS_XPLAN.DISPLAY);

EXPLAIN PLAN FOR SELECT * FROM ALERTA_STOCK WHERE ATENDIDA = 'N' AND TIENDA_ID = 1;
SELECT * FROM TABLE(DBMS_XPLAN.DISPLAY);
```

Advertencia: con las pocas filas de los datos semilla, el optimizador de Oracle puede elegir un recorrido completo de la tabla aunque el índice exista, porque es más barato. Para comparar con y sin índice hay que cargar un volumen de datos representativo y recolectar estadísticas (`DBMS_STATS.GATHER_TABLE_STATS`).

## 2. Fetch join contra N+1

Archivo: `src/main/java/com/demo/tienda/adapters/persistence/PedidoJpaRepository.java`.

- `listarConLineasPorTienda` usa `select distinct p from PedidoEntity p left join fetch p.lineas where p.tiendaId = :tiendaId ...`: trae pedidos y líneas en una sola consulta. Sin el `join fetch`, listar N pedidos dispararía 1 consulta para los pedidos más N consultas para sus líneas (problema N+1).
- `findById` lleva `@EntityGraph(attributePaths = "lineas")`, con el mismo efecto para un pedido individual.

Cómo comprobarlo: activar `spring.jpa.show-sql=true` (o el log `org.hibernate.SQL` en nivel DEBUG), listar los pedidos de una tienda con varios pedidos y contar las sentencias SQL emitidas: debe ser una para el listado, independientemente del número de pedidos.

## 3. Caché `catalogo`

Archivos: `src/main/java/com/demo/tienda/config/CacheConfig.java` y `src/main/java/com/demo/tienda/adapters/persistence/CatalogoRepositoryJpaAdapter.java`.

- `listarProductosActivos()` y `listarTiendas()` llevan `@Cacheable("catalogo")`: el catálogo cambia poco y se consulta en cada pantalla (selectores de tienda y productos).
- Limitaciones actuales, a tener en cuenta: la caché es en memoria de proceso (`ConcurrentMapCacheManager`), sin expiración ni invalidación. Si el catálogo cambia en la base de datos, la aplicación no lo ve hasta reiniciarse. Con varias instancias, cada una tiene su propia caché. Ambos métodos comparten la caché `catalogo` pero con claves explícitas (`'productos'` y `'tiendas'`), para que no colisionen al no tener parámetros.
- Para producción convendría una caché con expiración (por ejemplo Caffeine) o invalidación al modificar el catálogo.

## Mediciones

No hay mediciones realizadas. Cuando se tomen, anotar aquí el entorno, el volumen de datos y el resultado real; no incluir estimaciones.

| Escenario | Volumen de datos | Sin la optimización | Con la optimización | Cómo se midió | Fecha |
|---|---|---|---|---|---|
| (pendiente) | | | | | |
