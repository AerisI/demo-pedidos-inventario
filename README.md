# Demo: pedidos e inventario para tiendas

[![CI](https://github.com/AerisI/demo-pedidos-inventario/actions/workflows/ci.yml/badge.svg)](https://github.com/AerisI/demo-pedidos-inventario/actions/workflows/ci.yml)

Aplicación de ejemplo para una cadena de tiendas: gestión de pedidos, control de inventario por tienda, alertas de stock mínimo y reposición con un proveedor externo. Está pensada como muestra técnica: Java 21, Spring Boot 3 con APIs Jakarta EE, lógica de negocio crítica en paquetes **PL/SQL** sobre Oracle, integración **REST** y **SOAP**, pruebas unitarias y de integración, y documentación.

- Demo público: <https://demo-pedidos-inventario.onrender.com> (plan gratuito de Render con el perfil `demo`: H2 en lugar de Oracle; tras 15 min sin uso tarda alrededor de 1 min en despertar)
- Repositorio: <https://github.com/AerisI/demo-pedidos-inventario>

## Estado de verificación

Verificado en local (Windows 11, Docker Desktop, 16 de diciembre de 2026):

- `./mvnw verify` pasa: 90 pruebas unitarias, de capa web y del perfil `demo` (surefire) y 23 pruebas de integración `*IT` contra Oracle Free real con Testcontainers (failsafe). Genera el reporte de JaCoCo en `target/site/jacoco`.
- `docker compose up -d`: Oracle queda `healthy` y el proveedor simulado responde 201 a `POST /api/reposiciones`.
- La aplicación arranca contra ese Oracle: Flyway aplica V1 a V5, los paquetes PL/SQL compilan, Hibernate valida el esquema (`ddl-auto=validate`) y `/actuator/health` responde `UP`.
- Flujo completo por API contra datos reales: crear un pedido (201), confirmarlo (total con IVA del 19 % calculado en PL/SQL y stock descontado), confirmarlo otra vez (409), cancelarlo (stock devuelto), confirmar sin stock (409 sin cambios parciales), alerta creada al bajar del mínimo y cerrada al registrar la recepción, reposición al proveedor (201), 404 y 400 en formato ProblemDetail.
- SOAP: `/ws/disponibilidad?wsdl` publicado; la operación `consultarDisponibilidad` responde y un producto inexistente devuelve un SOAP Fault tipado `RecursoNoEncontrado`.
- Swagger UI y las cuatro pantallas web responden 200 con datos reales.
- `docker compose -f docker-compose.prod.yml up --build`: la imagen se construye, la app corre como usuario sin privilegios `tienda` con límite de 768 MiB y solo publica el puerto 8080. Consumo observado en reposo: app unos 512 MiB, Oracle unos 2,4 GiB, WireMock unos 127 MiB.
- CI en GitHub Actions: `./mvnw -B verify` pasa en `ubuntu-latest` (90 pruebas + 23 de integración con Testcontainers) y publica el reporte de JaCoCo como artefacto.

Pendiente de verificar:

- La interfaz web recorrida a mano en el navegador (crear y confirmar un pedido desde los formularios).

## Pantallas

| Ruta | Qué muestra |
|---|---|
| `/` | Resumen de una tienda: número de pedidos por estado y alertas de stock abiertas. Selector de tienda. |
| `/web/pedidos` | Pedidos de la tienda, con botones **Confirmar** y **Cancelar**, y un formulario para crear un pedido indicando la cantidad de cada producto. |
| `/web/inventario` | Existencias por producto; los productos con alerta abierta salen resaltados; botón **Pedir reposición** (solicita la mercancía al proveedor). |
| `/web/alertas` | Alertas de stock abiertas de todas las tiendas. |

Los errores de negocio (stock insuficiente, transición de estado inválida, etc.) se muestran como mensaje en la misma página. El menú superior enlaza a Swagger UI y al WSDL.

## Arquitectura

Arquitectura hexagonal (puertos y adaptadores). El dominio es Java puro: no depende de Spring, JPA ni Jackson. Los adaptadores implementan los puertos de salida y los puntos de entrada usan solo los puertos de entrada.

```mermaid
flowchart LR
    subgraph entrypoints["entrypoints (entrada)"]
        REST["rest<br/>API REST + OpenAPI"]
        SOAP["soap<br/>JAX-WS disponibilidad"]
        WEB["web<br/>Thymeleaf"]
    end

    subgraph domain["domain (Java puro)"]
        PIN["ports.in<br/>GestionarPedidosUseCase<br/>ConsultarInventarioUseCase<br/>ReabastecerUseCase"]
        SVC["service<br/>GestionPedidosService<br/>ConsultaInventarioService<br/>ReabastecimientoService"]
        MODEL["model<br/>Pedido, Producto, Tienda,<br/>Disponibilidad, AlertaStock..."]
        POUT["ports.out<br/>PedidoRepository, CatalogoRepository,<br/>InventarioPort, ProcesamientoPedidoPort,<br/>ProveedorPort"]
    end

    subgraph adapters["adapters (salida)"]
        PERS["persistence<br/>JPA"]
        PLSQL["plsql<br/>PKG_INVENTARIO / PKG_PEDIDOS"]
        PROV["proveedor<br/>cliente REST"]
    end

    DB[("Oracle Free")]
    EXT["Proveedor externo<br/>(WireMock en desarrollo)"]
    CFG["config<br/>composition root"]

    REST --> PIN
    SOAP --> PIN
    WEB --> PIN
    PIN --> SVC
    SVC --> MODEL
    SVC --> POUT
    POUT --> PERS
    POUT --> PLSQL
    POUT --> PROV
    PERS --> DB
    PLSQL --> DB
    PROV --> EXT
    CFG -. cablea .-> SVC
    CFG -. cablea .-> adapters
```

El paquete base es `com.demo.tienda`. `config/` es el composition root: crea los servicios del dominio y les inyecta los adaptadores.

## Cómo correrlo en local

Requisitos: Java 21 y Docker con Docker Compose. Maven no hace falta: se usa `./mvnw`.

1. Crear el archivo de variables (no se versiona) y cambiar las contraseñas:

   ```bash
   cp .env.example .env
   ```

   Edite `ORACLE_PASSWORD` y `APP_USER_PASSWORD`, y ponga el mismo valor de `APP_USER_PASSWORD` en `DB_PASSWORD`.

2. Levantar Oracle y el proveedor simulado:

   ```bash
   docker compose up -d
   docker compose ps          # oracle debe pasar a "healthy" (el primer arranque tarda unos minutos)
   ```

   El proveedor simulado (WireMock) queda en `http://localhost:8089`; por ejemplo, `POST /api/reposiciones` responde 201.

3. Arrancar la aplicación con las variables del `.env` cargadas en el entorno.

   Linux/macOS/Git Bash:

   ```bash
   set -a; source .env; set +a
   ./mvnw spring-boot:run
   ```

   PowerShell:

   ```powershell
   Get-Content .env | Where-Object { $_ -match '^\s*[^#\s].*=' } | ForEach-Object {
       $n, $v = $_ -split '=', 2; [Environment]::SetEnvironmentVariable($n.Trim(), $v.Trim())
   }
   ./mvnw spring-boot:run
   ```

   Flyway crea el esquema, los índices, los datos semilla y los paquetes PL/SQL al arrancar.

4. Abrir <http://localhost:8080>.

### Todo en contenedores

```bash
docker compose -f docker-compose.prod.yml up --build
```

Levanta `app` (puerto 8080), `oracle` y `proveedor`; solo `app` publica puerto. Las contraseñas llegan por `.env`. El límite de memoria de `app` se ajusta con `APP_MEM_LIMIT` (por defecto 768m).

### Perfil `demo` (sin Oracle, para el demo público)

El demo público corre en un plan gratuito de 512 MB, donde Oracle no cabe. Para eso existe el perfil `demo`:

- Base de datos H2 en memoria en modo Oracle, con las mismas migraciones V1 a V3 (esquema, índices y datos semilla). Los datos se reinician en cada arranque.
- En lugar de los paquetes PL/SQL, los puertos `InventarioPort` y `ProcesamientoPedidoPort` se implementan con adaptadores Java en `adapters/demo`, que replican las mismas reglas (bloqueo de stock, IVA del 19 %, alertas, transiciones). El proveedor externo se sustituye por uno simulado.
- El dominio, los casos de uso y los puntos de entrada son exactamente los mismos: solo cambian los adaptadores, que es lo que permite la arquitectura hexagonal.
- `PerfilDemoTest` recorre las reglas de negocio con este perfil, y las pruebas `*IT` siguen cubriendo el PL/SQL real en Oracle.

```bash
docker build -t tienda .
docker run -p 8080:8080 -e SPRING_PROFILES_ACTIVE=demo -e JAVA_OPTS="-Xmx256m -XX:+UseSerialGC" tienda
```

Medido con 512 MB y 0,1 CPU: unos 260 MiB de memoria y alrededor de 90 s de arranque.

## Enlaces útiles (con la aplicación en marcha)

| Qué | URL |
|---|---|
| Interfaz web | <http://localhost:8080/> |
| Swagger UI (API REST) | <http://localhost:8080/swagger-ui.html> (redirige a `/swagger-ui/index.html`) |
| Definición OpenAPI | <http://localhost:8080/v3/api-docs> |
| WSDL del servicio SOAP | <http://localhost:8080/ws/disponibilidad?wsdl> |
| Estado de salud | <http://localhost:8080/actuator/health> |

Endpoints REST principales: `POST/GET /api/pedidos`, `POST /api/pedidos/{id}/confirmar`, `POST /api/pedidos/{id}/cancelar`, `GET /api/inventario`, `GET /api/inventario/disponibilidad`, `GET /api/inventario/alertas`, `POST /api/reposiciones` y `POST /api/reposiciones/recepcion`.

## Cómo correr las pruebas

```bash
./mvnw test      # unitarias y de capa web (*Test); no necesitan Docker
./mvnw verify    # además las de integración (*IT) con Testcontainers; necesitan Docker
```

- Las pruebas de integración levantan Oracle Free (`gvenzl/oracle-free:23-slim`, la misma imagen que `docker-compose.yml`) con Testcontainers y aplican las migraciones Flyway reales.
- El reporte de cobertura JaCoCo se genera en `target/site/jacoco/index.html` con `./mvnw verify`.
- La integración continua (`.github/workflows/ci.yml`) ejecuta `./mvnw -B verify` en cada push y pull request.

## Requisitos de la vacante y dónde se demuestran

| Requisito | Dónde se demuestra |
|---|---|
| Java | Java 21 en todo el proyecto; dominio puro en `src/main/java/com/demo/tienda/domain/` (modelo, puertos, servicios). |
| JEE (Jakarta EE) | JPA/Jakarta Persistence en `src/main/java/com/demo/tienda/adapters/persistence/`; servicio JAX-WS en `src/main/java/com/demo/tienda/entrypoints/soap/`; Bean Validation en `src/main/java/com/demo/tienda/entrypoints/rest/dto/`. |
| PL/SQL | Paquetes `PKG_INVENTARIO` y `PKG_PEDIDOS`: `src/main/resources/db/migration/V4__pkg_inventario.sql` y `V5__pkg_pedidos.sql`; llamados desde `src/main/java/com/demo/tienda/adapters/plsql/`. |
| Pruebas unitarias | `src/test/java/com/demo/tienda/domain/` (modelo y servicios), `src/test/java/com/demo/tienda/adapters/proveedor/ProveedorRestAdapterTest.java` (WireMock) y `src/test/java/com/demo/tienda/entrypoints/` (REST con MockMvc y SOAP). |
| Pruebas de integración | `src/test/java/com/demo/tienda/adapters/OracleIntegrationTest.java` (base con Testcontainers) y los `*IT` en `src/test/java/com/demo/tienda/adapters/persistence/` y `src/test/java/com/demo/tienda/adapters/plsql/`. Sin ejecutar todavía (sin Docker). |
| Optimización de rendimiento | Índices en `src/main/resources/db/migration/V2__indices.sql`, fetch join en `PedidoJpaRepository.java`, caché en `config/CacheConfig.java`; explicado en [docs/rendimiento.md](docs/rendimiento.md). Sin mediciones tomadas aún. |
| Documentación técnica y funcional | Este README, [docs/rendimiento.md](docs/rendimiento.md), [docs/soporte.md](docs/soporte.md), OpenAPI/Swagger configurado en `src/main/java/com/demo/tienda/config/OpenApiConfig.java`, y Javadoc en el código. |
| Integración de aplicaciones | SOAP: `src/main/java/com/demo/tienda/entrypoints/soap/`; cliente REST del proveedor: `src/main/java/com/demo/tienda/adapters/proveedor/`; proveedor simulado: `proveedor-simulado/mappings/reposiciones.json`. |
| Soporte (tercer nivel) | Guía de diagnóstico en [docs/soporte.md](docs/soporte.md); traducción de errores Oracle en `src/main/java/com/demo/tienda/adapters/plsql/TraductorErroresOracle.java`; respuestas de error RFC 9457 en `src/main/java/com/demo/tienda/entrypoints/rest/ManejadorErroresRest.java`. |

## Estructura del repositorio

```
src/main/java/com/demo/tienda/
  domain/        modelo, puertos (in/out) y servicios; Java puro
  adapters/      persistence (JPA), plsql, proveedor (REST)
  entrypoints/   rest, soap, web
  config/        composition root, caché, OpenAPI
src/main/resources/
  db/migration/  Flyway: esquema, índices, datos semilla, paquetes PL/SQL
  templates/     vistas Thymeleaf
proveedor-simulado/mappings/   mappings de WireMock
docker-compose.yml             Oracle y proveedor para desarrollo
docker-compose.prod.yml        aplicación completa en contenedores
Dockerfile                     imagen de la aplicación
docs/                          rendimiento y soporte
```
