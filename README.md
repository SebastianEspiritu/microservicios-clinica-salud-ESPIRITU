# Laboratorios 11 al 15 – Microservicios con Spring Boot

**Curso:** Desarrollo de Aplicaciones Web Avanzado – Tecsup
**Alumno:** Sebastián Espíritu

- **Lab 11 – Creación de Microservicios:** tienda (cliente, categoría, producto, pedido) y la actividad Clínica "Salud Integral".
- **Lab 12 – Comunicación entre Servicios:** Eureka Server y OpenFeign sobre los servicios de la tienda.
- **Lab 13 – Service Discovery y Gateway:** `gateway-service` (Spring Cloud Gateway) como punto de entrada único en el puerto 8080.
- **Lab 14 – Config Server y Resiliencia:** configuración centralizada en GitHub ([config-repo](https://github.com/SebastianEspiritu/config-repo)) y los patrones Circuit Breaker, Retry y Bulkhead con Resilience4j.
- **Lab 15 – Observabilidad:** Actuator, métricas con Micrometer y Prometheus, y dashboards en Grafana.

## Proyectos

| Proyecto | Puerto | Base de datos | Tecnología | Endpoint base |
|---|---|---|---|---|
| **config-server** | 8888 | – | Boot 3.5 + Spring Cloud Config Server | `/{servicio}/{perfil}` |
| **eureka-server** | 8761 | – | Boot 3.5 + Eureka Server | dashboard `http://localhost:8761` |
| **gateway-service** | 8080 | – | Boot 3.5 + Spring Cloud Gateway + Eureka Client | `/api/categorias`, `/api/productos`, `/api/clientes`, `/api/pedidos` |
| cliente-service | 8081 | bd_cliente_dev | Boot 3.5 + Eureka Client | `/api/clientes` |
| categoria-service | 8082 | bd_categoria_dev | Boot 3.5 + Eureka Client | `/api/categorias` |
| producto-service | 8083 | bd_producto_dev | Boot 3.5 + Eureka + **OpenFeign** | `/api/productos` |
| pedido-service | 8084 | bd_pedido_dev | Boot 3.5 + Eureka + **OpenFeign** | `/api/pedidos` |
| paciente-service | 8085 | bd_paciente | Boot 4.1 | `/api/pacientes` |
| medico-service | 8086 | bd_medico | Boot 4.1 | `/api/especialidades`, `/api/medicos` |
| cita-service | 8087 | bd_cita | Boot 4.1 + RestClient | `/api/citas` |

Los servicios de la tienda usan **Spring Boot 3.5.15 + Spring Cloud 2025.0.0**, como pide la guía del Lab 12, porque Spring Cloud 2025.0 no es compatible con Spring Boot 4. Los servicios de la clínica siguen en Spring Boot 4.1.0 (Lab 11). Todos se compilan con Java 25.

Desde el Lab 14, los perfiles `dev` (activo) y `prod` de los servicios de la tienda ya no están en el proyecto: se leen del Config Server, que los toma del repositorio [config-repo](https://github.com/SebastianEspiritu/config-repo).

## Cómo ejecutar

1. Iniciar MySQL (XAMPP), con usuario `root` sin contraseña. Las bases de datos se crean solas.
2. Abrir la carpeta en IntelliJ y recargar Maven (pestaña **m** → 🔄).
3. Ejecutar en este orden:
   1. `ConfigServerApplication` (puerto 8888). Debe iniciar **antes** que los servicios de la tienda, porque de él obtienen su puerto y su base de datos.
   2. `EurekaServerApplication`. Esperar a que abra `http://localhost:8761`.
   3. `CategoriaServiceApplication`, `ClienteServiceApplication`, `ProductoServiceApplication` y `PedidoServiceApplication`.
   4. `GatewayServiceApplication` (puerto 8080).
   5. (Clínica, opcional) `PacienteServiceApplication`, `MedicoServiceApplication` y `CitaServiceApplication`.
4. En `http://localhost:8761` deben aparecer **CATEGORIA-SERVICE, CLIENTE-SERVICE, PRODUCTO-SERVICE, PEDIDO-SERVICE y GATEWAY-SERVICE**. Al registrarse pueden tardar unos 30 segundos.
5. Importar en Postman `postman/Lab11-Microservicios.postman_collection.json` y ejecutar la carpeta **Lab 12** en orden luego **Lab 13 - API Gateway (8080)** y **Lab 14 - Config Server y Resilience4j**.

## Lab 12 – Comunicación entre servicios

### Eureka
`eureka-server` (`@EnableEurekaServer`) es el registro de servicios. Cada servicio de la tienda tiene `@EnableDiscoveryClient` y en su YAML se registra en `http://localhost:8761/eureka`.

### producto-service → categoria-service (OpenFeign)
- `CategoriaClient` es un `@FeignClient(name = "categoria-service")`: usa el **nombre registrado en Eureka**, no la URL.
- `Producto.categoria` es `@Transient`: no se guarda en la BD, se completa al consultar.
- Al registrar un producto se valida que la categoría exista. Si no existe, responde 404.

### pedido-service → cliente-service y producto-service (OpenFeign)
- El pedido guarda **solo** `clienteId`, `productoId`, `cantidad`, `fecha` y `estado`. No duplica datos ni tiene relaciones JPA con otros servicios.
- Usa los clientes Feign `ClienteClient` y `ProductoClient`.
- `GET /api/pedidos/{id}`:
  1. Busca el pedido en su BD.
  2. Obtiene el cliente con Feign.
  3. Obtiene el producto con Feign.
  4. Devuelve la respuesta completa, incluido el `total` (precio × cantidad).
- Al registrar valida que el cliente exista y esté ACTIVO, que el producto exista y que haya stock suficiente.
- **No se elimina** un pedido. Sus estados son `PENDIENTE → ATENDIDO | ANULADO`:
  - `PUT /api/pedidos/{id}/estado` cambia el estado.
  - `PUT /api/pedidos/{id}/anular` anula el pedido.

### Validaciones
- **Pedido:** `clienteId` y `productoId` obligatorios; `cantidad` mayor a cero.
- **Cliente:** nombre, apellidos, dirección, estado y `nroDni` obligatorios; el DNI debe tener exactamente 8 dígitos.
- **Producto:** nombre obligatorio y precio mayor a cero.

Ejemplo de `GET /api/pedidos/1`:
```json
{
  "id": 1,
  "fecha": "2026-11-13",
  "cantidad": 2,
  "estado": "PENDIENTE",
  "total": 5000.0,
  "cliente": { "id": 1, "nombre": "Carlos", "apellidos": "Ramirez", "nroDni": "45678912", "...": "..." },
  "producto": { "id": 1, "nombre": "Laptop", "precio": 2500.0, "stock": 10 }
}
```

## Lab 11 – Creación de microservicios

- **Tienda:** CRUD de categoría, cliente y producto con DTO, Bean Validation, `GlobalExceptionHandler` y configuración YAML con perfiles.
- **Clínica "Salud Integral":**
  - **paciente-service:** CRUD de pacientes.
  - **medico-service:** médicos, especialidades y horarios.
  - **cita-service:** registro y estados de citas, y atención. Valida paciente, médico y horario con `RestClient`.

## Lab 15 – Observabilidad: Actuator, Prometheus y Grafana

### Actuator y Micrometer
- **cliente, categoría, producto, pedido y gateway** tienen `spring-boot-starter-actuator` y `micrometer-registry-prometheus`.
- En su `application.yml` se exponen **todos** los endpoints (`management.endpoints.web.exposure.include: "*"`), el detalle de `health` y la exportación a Prometheus. Además cada métrica lleva la etiqueta `application=<nombre del servicio>` para distinguirla en Prometheus y Grafana.
- Endpoints principales (cliente 8081, categoría 8082, producto 8083, pedido 8084, gateway 8080):
  - `/actuator`: lista de endpoints disponibles.
  - `/actuator/health`: estado del servicio, la BD, el Config Server, Eureka, el disco y los circuit breakers.
  - `/actuator/metrics` y `/actuator/metrics/{nombre}`: métricas de la JVM, HTTP, HikariCP y Resilience4j.
  - `/actuator/prometheus`: las mismas métricas en el formato que lee Prometheus.

### Prometheus
1. Descargar la versión para Windows desde <https://prometheus.io/download/> y descomprimirla en `C:\prometheus`.
2. Reemplazar `C:\prometheus\prometheus.yml` por [`observabilidad/prometheus.yml`](observabilidad/prometheus.yml). Ese archivo lee cada 5 s el endpoint `/actuator/prometheus` de los 5 servicios.
3. Ejecutar en `C:\prometheus`: `prometheus.exe --config.file=prometheus.yml`
4. Abrir `http://localhost:9090/targets`: todos los servicios deben estar **UP**. En `http://localhost:9090` se pueden consultar métricas como `up` o `http_server_requests_seconds_count`.

### Grafana
1. Instalar Grafana para Windows desde <https://grafana.com/grafana/download?platform=windows> e ingresar a `http://localhost:3000` (usuario `admin`, contraseña `admin`; la primera vez pide cambiarla).
2. **Connections → Data sources → Add data source → Prometheus**, URL `http://localhost:9090` → **Save & test**.
3. **Dashboards → New → Import** → subir [`observabilidad/grafana-dashboard-microservicios.json`](observabilidad/grafana-dashboard-microservicios.json) y elegir el data source Prometheus.

El dashboard muestra: estado UP/DOWN de cada servicio, peticiones por segundo, tiempo de respuesta, memoria y CPU de la JVM, estado de los circuit breakers, llamadas disponibles en el bulkhead, hilos y conexiones a la base de datos.

## Conclusiones – Lab 15

1. **Spring Boot Actuator** convierte cada microservicio en un servicio observable: `/actuator/health` muestra en un solo lugar el estado de la base de datos, del Config Server, de Eureka, del disco y de los circuit breakers.
2. **Micrometer** registra métricas sin escribir código adicional (peticiones HTTP, memoria, CPU, hilos, conexiones a la BD y estados de Resilience4j), y con `micrometer-registry-prometheus` las publica en el formato que entiende Prometheus.
3. **Prometheus** recolecta periódicamente (*scrape*) las métricas de todos los servicios y guarda su historial; en `/targets` se ve de inmediato qué servicio está caído (`up = 0`).
4. **Grafana** convierte esas métricas en dashboards que se actualizan en tiempo real, lo que permite detectar a simple vista picos de tráfico, servicios lentos o un circuit breaker abierto.
5. En una arquitectura de microservicios la observabilidad es indispensable: al haber muchos servicios independientes, solo con métricas centralizadas y etiquetadas por servicio (`application`) se puede saber dónde está un problema. Exponer todos los endpoints (`"*"`) sirve en desarrollo, pero en producción deben restringirse.

## Lab 14 – Config Server y patrones de resiliencia

### Config Server
- `config-server` (`@EnableConfigServer`, puerto **8888**) lee la configuración del repositorio de GitHub [SebastianEspiritu/config-repo](https://github.com/SebastianEspiritu/config-repo).
- En `config-repo` cada servicio tiene `<servicio>.yml` (común), `<servicio>-dev.yml` (puerto 808x, BD local) y `<servicio>-prod.yml` (puerto 909x, BD en `servidor`). Están los cuatro servicios: categoría, producto y, como actividad, **cliente** y **pedido**.
- Los servicios tienen `spring-cloud-starter-config` y en su `application.yml` solo queda el nombre, el perfil activo, `spring.config.import: optional:configserver:http://localhost:8888` y Eureka. Se eliminaron `application-dev.yml` y `application-prod.yml`.
- Pruebas: `http://localhost:8888/categoria-service/default`, `/producto-service/default`, `/cliente-service/default`, `/pedido-service/default` y `/producto-service/dev`.

### Resilience4j
Dependencias en producto-service y pedido-service: `resilience4j-spring-boot3`, `spring-boot-starter-aop` (sin AOP las anotaciones no hacen nada) y `spring-boot-starter-actuator`.

| Servicio | Llamada protegida | Patrones | Clase |
|---|---|---|---|
| producto-service | → categoria-service | Circuit Breaker + Retry + Bulkhead | `CategoriaCircuitService` |
| pedido-service | → cliente-service | Circuit Breaker + **Retry** | `ClienteCircuitService` |
| pedido-service | → producto-service | Circuit Breaker + **Bulkhead** | `ProductoCircuitService` |

- **Circuit Breaker** (`slidingWindowSize: 5`, `minimumNumberOfCalls: 3`, `failureRateThreshold: 50`, `waitDurationInOpenState: 10s`): si al menos la mitad de las últimas llamadas falla, el circuito se abre y durante 10 s responde directamente con el fallback, sin llamar al servicio caído.
- **Retry** (`maxAttempts: 3`, `waitDuration: 2s`): repite una llamada fallida hasta 3 veces antes de usar el fallback.
- **Bulkhead** (`maxConcurrentCalls: 2`, `maxWaitDuration: 1s`): permite como máximo 2 llamadas simultáneas; la tercera espera 1 s y luego recibe el fallback.
- Los **fallback** devuelven datos temporales (`Categoría/Cliente/Producto temporal no disponible`). Un **404** no se trata como falla: se propaga el error para no ocultar un registro inexistente. Al **registrar** un producto o pedido, si el dato viene del fallback se responde **503** para no guardar datos sin validar.
- El fallback se declara en la anotación **externa** (Retry o Circuit Breaker). Resilience4j aplica Retry → Circuit Breaker → Bulkhead; si el fallback estuviera también en la anotación interna, esta respondería primero y Retry nunca reintentaría.
- Demoras simuladas en `GET /{id}` con `simulacion.demora-ms` en el `application.yml`: categoría **10 s**, cliente **5 s** y producto **10 s** (poner `0` para desactivarlas).
- pedido-service espera como máximo **3 s** a cliente-service (`read-timeout: 3000`). Como cliente tarda 5 s, cada intento vence y Retry lo repite.
- Estado de los patrones: `/actuator/circuitbreakers`, `/actuator/retries`, `/actuator/bulkheads` y `/actuator/health`.
- Prueba del Bulkhead con peticiones simultáneas: `powershell -ExecutionPolicy Bypass -File pruebas\lab14-bulkhead.ps1`.

### Retry vs Bulkhead
| | Retry | Bulkhead |
|---|---|---|
| Problema que resuelve | Fallas **temporales** (un corte breve, un tiempo de espera vencido) | **Saturación**: un servicio lento acapara los hilos del que lo consume |
| Qué hace | Repite la misma llamada varias veces, esperando entre intentos | Limita cuántas llamadas simultáneas se hacen al servicio |
| Efecto | La petición tarda más, pero puede terminar bien si el error era pasajero | Las peticiones que exceden el límite reciben el fallback de inmediato y el resto del sistema sigue atendiendo |
| Cuándo usarlo | Operaciones de lectura o idempotentes con fallas intermitentes | Dependencias lentas o con recursos limitados que no deben bloquear todo el servicio |
| Cuándo evitarlo | Si el servicio está caído por mucho tiempo (por eso se combina con Circuit Breaker) o si la operación no se puede repetir sin efectos | Si el servicio es rápido y estable, porque limita el paralelismo sin necesidad |

## Conclusiones – Lab 14

1. **Spring Cloud Config** centraliza la configuración en un repositorio Git: puertos, bases de datos y mensajes se cambian en `config-repo` sin recompilar los microservicios, y los perfiles `dev` y `prod` se separan en archivos propios.
2. El **Circuit Breaker** evita que la caída de un servicio se propague: cuando categoria-service o cliente-service fallan, el consumidor deja de llamarlos durante un tiempo y responde con un fallback en lugar de un error 500.
3. El **Retry Pattern** sirve para fallas temporales; en la prueba, cada consulta a cliente-service se intentó 3 veces con 2 s de espera antes de usar el fallback. Debe combinarse con un tiempo máximo de espera y con el Circuit Breaker para no esperar indefinidamente.
4. El **Bulkhead Pattern** aísla los recursos: con solo 2 llamadas simultáneas permitidas a producto-service, de 4 peticiones simultáneas 2 obtuvieron el producto (25 s) y las otras 2 recibieron el fallback en 6 s, en vez de quedar bloqueadas esperando a un servicio lento.
5. El orden y la configuración de los patrones importan: el fallback debe ir en la anotación externa, los errores de negocio (404) no deben contarse como fallas, y Actuator (`/actuator/circuitbreakers`, `/actuator/health`) permite comprobar el estado real de cada patrón.

## Lab 13 – Service Discovery y API Gateway

### gateway-service
- Proyecto Spring Boot 3.5.15 con **Spring Cloud Gateway**, **Eureka Discovery Client**, **LoadBalancer** y **Actuator**.
- Se registra en Eureka como `gateway-service` y escucha en el puerto **8080**.
- Cada ruta usa `uri: lb://<nombre-en-eureka>`: el gateway pregunta a Eureka dónde está el servicio y el LoadBalancer elige la instancia.

| Ruta en el gateway | Servicio destino |
|---|---|
| `http://localhost:8080/api/categorias/**` | `lb://categoria-service` |
| `http://localhost:8080/api/productos/**` | `lb://producto-service` |
| `http://localhost:8080/api/clientes/**` | `lb://cliente-service` *(actividad)* |
| `http://localhost:8080/api/pedidos/**` | `lb://pedido-service` *(actividad)* |

- Con `discovery.locator.enabled: true` también se puede llamar por el nombre del servicio, por ejemplo `http://localhost:8080/cliente-service/api/clientes`.
- Las rutas cargadas se ven en `http://localhost:8080/actuator/gateway/routes`.

### Actividad
Se publicaron **cliente-service** y **pedido-service** en el gateway con las rutas `/api/clientes/**` y `/api/pedidos/**`. Ahora todo el sistema se consume desde el puerto 8080 y el cliente ya no necesita conocer los puertos 8081–8084.

## Conclusiones – Lab 13

1. El **API Gateway** es el punto de entrada único del sistema: el cliente solo conoce `localhost:8080` y no los puertos de cada microservicio.
2. Al combinarlo con **Eureka**, las rutas usan el nombre del servicio (`lb://cliente-service`) en lugar de una URL fija, así un servicio puede cambiar de puerto o de máquina sin tocar el gateway.
3. El prefijo `lb://` activa **Spring Cloud LoadBalancer**, que reparte las peticiones entre las instancias registradas; levantar más instancias de un servicio basta para escalarlo.
4. Publicar un servicio nuevo, como cliente-service y pedido-service en la actividad, solo requiere agregar una ruta con su `Path` en el YAML, sin cambiar el código de los microservicios.
5. Centralizar el acceso en el gateway permite aplicar en un solo lugar temas transversales como logs, seguridad, CORS o filtros, y **Actuator** ayuda a revisar las rutas activas y diagnosticar errores.

## Conclusiones – Lab 12

1. **Eureka** actúa como directorio de servicios. Cada microservicio se registra con su nombre y los demás lo encuentran sin conocer su IP ni su puerto, lo que facilita escalar y mover servicios.
2. **OpenFeign** permite consumir otro microservicio declarando solo una interfaz con anotaciones, con mucho menos código que hacer las peticiones HTTP a mano.
3. Cada servicio guarda **solo los identificadores** de los datos de otros servicios y completa la información en tiempo real con Feign. Así se evita duplicar datos y se respeta la regla de no compartir bases de datos.
4. Los campos `@Transient` y los DTOs de respuesta permiten devolver información combinada de varios servicios sin crear relaciones JPA entre ellos.
5. La comunicación entre servicios necesita manejar fallos (servicio caído, registro inexistente). Responder con códigos claros (404, 503) y validar los datos antes de guardar hace al sistema más robusto. También es importante que las versiones de Spring Boot y Spring Cloud sean compatibles.

## Conclusiones – Lab 11

1. La arquitectura de microservicios divide el sistema en servicios pequeños e independientes, cada uno con su propia base de datos y puerto.
2. Separar las capas y usar DTOs con Bean Validation desacopla la API de las entidades JPA y evita datos inválidos.
3. `@RestControllerAdvice` centraliza el manejo de errores con respuestas uniformes.
4. Sin FOREIGN KEY entre servicios, las relaciones se validan con comunicación REST.
5. Los perfiles YAML (`dev` y `prod`) cambian la configuración según el ambiente sin modificar el código.
