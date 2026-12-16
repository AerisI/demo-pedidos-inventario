# Guía de soporte y diagnóstico

Guía corta para diagnosticar incidencias de la aplicación. Las rutas son relativas a la raíz del repositorio.

## 1. Comprobar que la aplicación está viva

- `GET /actuator/health`: estado general. Solo están expuestos los endpoints `health` e `info` (`src/main/resources/application.yml`). Si responde `DOWN`, suele indicar que la base de datos no responde.
- En contenedores: `docker compose ps` (el servicio `oracle` debe estar `healthy`).

## 2. Dónde mirar los logs

- Aplicación ejecutada con `./mvnw spring-boot:run`: la salida de la propia consola.
- Aplicación en contenedor: `docker compose -f docker-compose.prod.yml logs -f app` (y `oracle`, `proveedor` para los otros servicios). En desarrollo: `docker compose logs -f oracle proveedor`.
- Los errores no controlados se registran con nivel ERROR y traza en `ManejadorErroresRest`; los fallos de servicios externos, con nivel WARN.
- Para ver las sentencias SQL: nivel DEBUG del logger `org.hibernate.SQL`.
- Las migraciones Flyway se registran al arrancar; si fallan, la aplicación no arranca y el log indica el script (`V1` a `V5` en `src/main/resources/db/migration/`).

## 3. Errores de Oracle de la lógica de negocio

Los paquetes PL/SQL (`V4__pkg_inventario.sql`, `V5__pkg_pedidos.sql`) lanzan errores propios con `RAISE_APPLICATION_ERROR`. `TraductorErroresOracle` (`src/main/java/com/demo/tienda/adapters/plsql/`) los convierte en excepciones del dominio, y `ManejadorErroresRest` en respuestas HTTP (formato ProblemDetail, RFC 9457).

| Código | Significado | Origen | Excepción de dominio | HTTP |
|---|---|---|---|---|
| ORA-20001 | Stock insuficiente, o no existe stock del producto en la tienda (al reservar, liberar o reponer) | `PKG_INVENTARIO` (y `PKG_PEDIDOS.confirmar_pedido`, que reserva stock) | `StockInsuficienteException` | 409 |
| ORA-20002 | El pedido no existe o su estado no permite la operación (por ejemplo confirmar un pedido que no está `CREADO`, o cancelar uno ya cancelado) | `PKG_PEDIDOS` | `TransicionInvalidaException` | 409 |

Cómo diagnosticar:

1. Buscar en el log el mensaje completo; el texto del PL/SQL incluye producto, tienda, cantidad disponible y solicitada, o el estado del pedido.
2. ORA-20001: consultar el stock real, `SELECT CANTIDAD, STOCK_MINIMO FROM STOCK WHERE PRODUCTO_ID = :p AND TIENDA_ID = :t`. Si no hay fila, el producto no tiene stock registrado en esa tienda.
3. ORA-20002: consultar el estado, `SELECT ESTADO FROM PEDIDO WHERE ID = :id`. Transiciones válidas: `CREADO` a `CONFIRMADO` o `CANCELADO`, y `CONFIRMADO` a `CANCELADO`.
4. Cualquier otro error de base de datos se traduce a un error interno (HTTP 500) con la causa original en el log; no se expone detalle al cliente.

Otros códigos HTTP de la API: 400 (solicitud inválida o validación), 404 (producto, tienda o pedido inexistente), 503 (servicio externo no disponible).

## 4. Proveedor externo

- La reposición llama al proveedor por REST (`src/main/java/com/demo/tienda/adapters/proveedor/ProveedorRestAdapter.java`); la URL sale de `PROVEEDOR_URL`.
- Si el proveedor no responde, el adaptador lanza `ProveedorNoDisponibleException`, que la API traduce a 503 y la interfaz web muestra como mensaje genérico.
- En desarrollo, el proveedor es WireMock (`http://localhost:8089`). Comprobar que responde: `POST /api/reposiciones` debe devolver 201. Los mappings están en `proveedor-simulado/mappings/`.

## 5. Problemas habituales de arranque

| Síntoma | Causa probable |
|---|---|
| La aplicación no arranca y se queja de `DB_URL`, `DB_USER` o `DB_PASSWORD` | Variables de entorno sin cargar desde `.env` (ver README). |
| `docker compose` falla indicando que falta `ORACLE_PASSWORD` o `APP_USER_PASSWORD` | Falta el archivo `.env` o esas variables están vacías. |
| Conexión rechazada o `ORA-12514` | Oracle aún está arrancando (el primer arranque tarda varios minutos) o el servicio `FREEPDB1` no está listo; esperar a que `oracle` esté `healthy`. |
| Falla una migración Flyway | Revisar el script indicado en el log; si la base quedó a medias, recrear el volumen `oracle-data` en desarrollo. |
