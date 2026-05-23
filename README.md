# Prueba Técnica — Desarrollador TI Sénior
## Seguros Bolívar | API de Gestión de Pólizas de Arrendamiento

**Candidato:** Juan García  
**Posición:** Desarrollador TI Sénior  
**Stack:** Java 17 + Spring Boot 3.2 + H2 + MapStruct + Lombok

---

## Instrucciones de instalación y ejecución

```bash
# Clonar el repositorio
git clone <URL_REPO>
cd polizas-api

# Compilar y ejecutar tests
./mvnw clean test

# Ejecutar la aplicación
./mvnw spring-boot:run

# La API estará disponible en:
# http://localhost:8080/swagger-ui.html   ← Documentación interactiva
# http://localhost:8080/actuator/health   ← Health check
# http://localhost:8080/h2-console        ← Consola H2 (solo dev)

# Ejemplo de llamadas con curl:
curl -H "x-api-key: 123456" http://localhost:8080/api/v1/polizas
curl -H "x-api-key: 123456" http://localhost:8080/api/v1/polizas?tipo=COLECTIVA
curl -H "x-api-key: 123456" http://localhost:8080/api/v1/polizas/2/riesgos
```

### Datos de prueba disponibles al iniciar

| ID | Tipo | Estado | Tomador |
|----|------|--------|---------|
| 1 | INDIVIDUAL | ACTIVA | Carlos Rodríguez Martínez |
| 2 | COLECTIVA | ACTIVA | Inmobiliaria XYZ Ltda. (2 riesgos) |
| 3 | INDIVIDUAL | CANCELADA | Laura Patricia Gómez |

---

## MÓDULO 1 — Diseño de Sistema

### 1.1 Arquitectura de Alto Nivel

La plataforma está diseñada como un ecosistema de microservicios desacoplados que gestionan el ciclo de vida completo de las pólizas de seguros de arrendamiento.

**Componentes principales:**

- **API Gateway (Kong/AWS API Gateway):** Punto de entrada único. Centraliza autenticación mediante API Keys, aplica rate limiting, termina SSL y enruta el tráfico a los microservicios correspondientes. Ningún cliente externo accede directamente a los servicios internos.

- **Servicio de Pólizas (Spring Boot):** Núcleo del negocio. Gestiona el ciclo de vida completo de pólizas individuales y colectivas: creación, consulta, renovación y cancelación. Es el servicio que implementamos en esta prueba técnica.

- **Servicio de Riesgos (Spring Boot):** Gestiona los riesgos asociados a pólizas colectivas. En la implementación actual está integrado dentro del Servicio de Pólizas por simplicidad, pero en producción operaría como microservicio independiente.

- **Servicio de Notificaciones (Spring Boot):** Consume eventos del bus de mensajería y genera notificaciones por email/SMS a tomadores, asegurados y beneficiarios. Opera de manera completamente asíncrona.

- **Adaptador CORE (capa de integración):** Traduce las operaciones del dominio moderno al protocolo que entiende el CORE legado (WebLogic/SOAP). Es la barrera de aislamiento entre el mundo nuevo y el heredado.

**Flujo de una renovación de póliza de extremo a extremo:**

1. El cliente (sistema de gestión interno) envía `POST /api/v1/polizas/{id}/renovar` con el IPC al API Gateway.
2. El Gateway valida el header `x-api-key` y enruta la solicitud al Servicio de Pólizas.
3. El servicio valida que la póliza no esté cancelada, calcula el nuevo canon (`canon × (1 + IPC/100)`), genera el nuevo período de vigencia y persiste el estado `RENOVADA` en PostgreSQL.
4. El servicio publica un evento `POLIZA_RENOVADA` al bus de mensajería (Kafka/SQS).
5. El Adaptador CORE consume el evento y notifica al sistema legado vía SOAP.
6. El Servicio de Notificaciones consume el mismo evento y envía comunicaciones al tomador y beneficiario.
7. El Servicio de Pólizas retorna la póliza renovada al cliente con `200 OK`.

Los pasos 4-6 son asíncronos: si el CORE o el servicio de notificaciones fallan, la renovación ya está confirmada en base de datos y los eventos se reintentarán automáticamente.

---

### 1.2 Tres Patrones de Arquitectura Seleccionados

#### 1. Hexagonal Architecture (Ports & Adapters)

**Por qué:** En el contexto de seguros, donde el CORE legado (WebLogic) y los requisitos regulatorios cambian con frecuencia, es crítico que la lógica de negocio no esté acoplada a tecnologías específicas. Si mañana el CORE migra de SOAP a REST, o si la base de datos cambia de H2 a PostgreSQL en producción, esos cambios no deben tocar ninguna regla de negocio.

**Aplicación concreta:** La interfaz `CoreIntegrationService` es el puerto de salida del dominio. La clase `CoreIntegrationServiceImpl` es el adaptador que implementa ese puerto llamando al mock HTTP. Si el CORE real usa SOAP, se crea `CoreSoapAdapter implements CoreIntegrationService` sin modificar un solo método de `PolizaServiceImpl`. Los tests unitarios usan un `MockCoreIntegrationService` sin HTTP real.

**Beneficio medible:** El equipo puede cambiar la implementación de la integración con el CORE sin afectar los tests de negocio, reduciendo el riesgo en actualizaciones del sistema legado.

---

#### 2. Event-Driven (Mensajería Asíncrona)

**Por qué:** En una compañía de seguros, una renovación exitosa desencadena múltiples acciones: notificar al tomador, actualizar el sistema contable, generar documentos PDF, sincronizar con el regulador. Si todas estas acciones son síncronas dentro de la misma transacción HTTP, un fallo en el servicio de email puede hacer rollback de la renovación completa. Eso es inaceptable.

**Aplicación concreta:** Al renovar una póliza, el `PolizaServiceImpl` persiste el estado en base de datos y publica un evento `POLIZA_RENOVADA` a Kafka/SQS. El `NotificationService` y el `ContabilidadService` consumen ese evento de forma independiente con sus propios reintentos. Si el servicio de notificaciones está caído, el evento queda en la cola y se procesa en cuanto vuelve. La renovación ya fue exitosa y el cliente recibió su `200 OK`.

**Beneficio medible:** Desacoplamiento temporal entre productores y consumidores. Resiliencia ante fallos parciales de servicios secundarios. Escalabilidad independiente de cada consumidor.

---

#### 3. API Gateway con BFF (Backend for Frontend)

**Por qué:** Los sistemas de seguros tienen múltiples clientes: portal web de agentes, app móvil de tomadores, sistema B2B de inmobiliarias, y el CORE legado. Cada uno tiene necesidades distintas de datos y seguridad. Sin un Gateway, cada microservicio debe gestionar autenticación, CORS, throttling y versionamiento de forma duplicada.

**Aplicación concreta:** Kong o AWS API Gateway valida el `x-api-key` antes de que la solicitud llegue al Servicio de Pólizas. Aplica rate limiting por API Key (ej: 1000 rpm para el portal web, 100 rpm para clientes B2B), enruta según el path (`/api/v1/polizas` → Servicio Pólizas, `/api/v1/notificaciones` → Servicio Notificaciones), y termina SSL en la capa de infraestructura. Los microservicios internos se comunican sobre HTTP plano sin preocuparse por certificados.

**Beneficio medible:** Punto único de control de seguridad. Los microservicios solo necesitan validar que la solicitud viene del Gateway (IP interna), eliminando código de autenticación duplicado.

---

### 1.3 Modelo de Datos Principal

**Entidad `Poliza`**
- `id` (PK), `tipo` (INDIVIDUAL/COLECTIVA), `estado` (ACTIVA/CANCELADA/RENOVADA)
- `tomador` (not null): en INDIVIDUAL es el arrendatario; en COLECTIVA es la inmobiliaria
- `asegurado` (nullable): aplica solo a INDIVIDUAL; en COLECTIVA son los arrendatarios de cada riesgo
- `beneficiario` (not null): siempre el arrendador/propietario
- `canonMensual`, `prima` (BigDecimal, precisión 15,2): valores financieros
- `vigenciaInicio`, `vigenciaFin` (LocalDate): período de cobertura
- `createdAt`, `updatedAt` (LocalDateTime): auditoría automática

**Entidad `Riesgo`**
- `id` (PK), `polizaId` (FK → Poliza)
- `nombreArrendatario`, `direccionInmueble`: datos del inmueble asegurado
- `valorCanonRiesgo` (BigDecimal): canon específico del riesgo
- `estado` (ACTIVO/CANCELADO)
- `createdAt`, `updatedAt`: auditoría automática

**Relación clave:** `Poliza (1) ←→ (N) Riesgo`  
Una póliza COLECTIVA puede tener múltiples riesgos. Una póliza INDIVIDUAL tiene exactamente cero riesgos en la tabla `riesgos` (su único riesgo es la propia póliza). Esta restricción se valida en la capa de servicio, no en la base de datos.

---

### 1.4 Diagrama de Componentes

```
┌─────────────────────────────────────────────────────────────┐
│                      API GATEWAY (Kong)                      │
│              Auth · Rate Limit · SSL · Routing               │
└──────────────────────────┬──────────────────────────────────┘
                           │
          ┌────────────────┼─────────────────┐
          ▼                ▼                 ▼
┌─────────────────┐ ┌─────────────┐ ┌────────────────────┐
│ Servicio Pólizas│ │Serv. Riesgos│ │ Serv. Notificaciones│
│  (Spring Boot)  │ │(Spring Boot) │ │   (Spring Boot)    │
└────────┬────────┘ └──────┬──────┘ └─────────┬──────────┘
         │                 │                   │
         │         ┌───────┘                   │
         ▼         ▼                           │
   ┌──────────┐  ┌──────────┐      ┌───────────┴──────────┐
   │PostgreSQL│  │PostgreSQL│      │   Kafka / SQS Bus    │
   │(polizas) │  │(riesgos) │      │  (eventos dominio)   │
   └──────────┘  └──────────┘      └──────────────────────┘
         │
         ▼
┌─────────────────────────────────┐
│   Adapter CORE (WebLogic/SOAP)  │
│  Servicio agnóstico de edición  │
│       (capa media legada)       │
└─────────────────────────────────┘
```

---

### 1.5 Estrategias Transversales

#### Escalabilidad
- Despliegue en contenedores Docker orquestados con Kubernetes. HPA (Horizontal Pod Autoscaler) configura réplicas según CPU y RPS, permitiendo escalar el Servicio de Pólizas de 2 a 20 instancias en picos de renovaciones masivas.
- Base de datos con réplicas de lectura para `GET /polizas` (CQRS ligero). Las escrituras van al primario; las lecturas al réplica, reduciendo carga en el primario durante picos.
- Cache distribuido con Redis para pólizas activas consultadas frecuentemente. TTL de 5 minutos con invalidación por evento al renovar o cancelar.

#### Logs y Observabilidad
- Logs estructurados en JSON con Logback + Logstash appender, ingestados en ELK Stack o CloudWatch Logs.
- Trazabilidad distribuida con OpenTelemetry + Jaeger. Cada request recibe un `traceId` propagado entre microservicios vía headers HTTP.
- Métricas de negocio (renovaciones/hora, cancelaciones/día) expuestas vía Spring Actuator, consumidas por Prometheus y visualizadas en Grafana.
- Health checks en `/actuator/health` con indicadores de base de datos, Kafka y servicios dependientes.

#### Tolerancia a Fallos
- Circuit Breaker con Resilience4j en la integración con el CORE WebLogic. Si el CORE falla 5 veces consecutivas, el circuito se abre y las operaciones se encolan en Dead Letter Queue para reintento con backoff exponencial.
- Timeouts configurados: 5s de conexión, 30s de lectura para el CORE legado (que puede ser lento en operaciones SOAP complejas).
- Fallback: si el CORE no responde dentro del timeout, la operación de negocio ya está persistida en base de datos y el cliente recibe su respuesta. La notificación al CORE se reintenta de forma asíncrona.

#### Versionamiento de APIs
- Versionamiento por URL: `/api/v1/`, `/api/v2/`. Permite múltiples versiones en producción simultáneamente sin afectar clientes existentes.
- Header `Deprecation` y `Sunset` en endpoints de versiones antiguas, indicando la fecha de fin de soporte.
- Contrato OpenAPI 3.0 versionado en repositorio Git, generando SDKs de cliente automáticamente en cada release.

---

## MÓDULO 3 — Optimización de Base de Datos

### La consulta problemática

```sql
SELECT o.order_id, o.order_date, c.customer_name, o.total_amount
FROM orders o
JOIN customers c ON o.customer_id = c.customer_id
WHERE c.country = 'México';
```

Con 10M de filas en `orders` y 500K en `customers`, el motor está haciendo full table scan en ambas tablas. El plan de ejecución muestra `Seq Scan` en lugar de `Index Scan`.

---

### Estrategia 1 — Índices en columnas de filtro y join

El problema central es la ausencia de índices en las columnas usadas en `WHERE` y `JOIN`.

```sql
-- Índice compuesto en customers: la columna de filtro primero, luego la de join
CREATE INDEX idx_customers_country_id ON customers(country, customer_id);

-- Índice en orders para el join (si customer_id no es FK indexada)
CREATE INDEX idx_orders_customer_id ON orders(customer_id);
```

El optimizer ahora:
1. Usa `idx_customers_country_id` para encontrar IDs de clientes mexicanos en O(log N) en lugar de O(N)
2. Realiza nested loop join usando el índice en `orders.customer_id`

Resultado esperado: pasar de segundos a milisegundos en la mayoría de casos.

---

### Estrategia 2 — Particionamiento de tabla `orders` por fecha

Con 10M registros y crecimiento constante, el índice solo puede ser insuficiente a largo plazo. Si las consultas generalmente filtran por año, el particionamiento elimina particiones irrelevantes antes de aplicar índices:

```sql
-- Particionamiento por rango de año
CREATE TABLE orders (
    order_id BIGINT,
    order_date DATE,
    customer_id BIGINT,
    total_amount DECIMAL(15,2)
) PARTITION BY RANGE (YEAR(order_date));

CREATE TABLE orders_2023 PARTITION OF orders
    FOR VALUES FROM (2023) TO (2024);
CREATE TABLE orders_2024 PARTITION OF orders
    FOR VALUES FROM (2024) TO (2025);
```

Con partition pruning, una consulta que filtra `order_date >= '2024-01-01'` solo escanea `orders_2024`, reduciendo el dataset efectivo de 10M a ~2-3M filas. El índice opera sobre un dataset ya reducido.

---

### Estrategia 3 — Vista materializada para consultas frecuentes

Si esta consulta se ejecuta miles de veces por hora (reportes, dashboards), el mejor approach es pre-computar el resultado:

```sql
-- Vista materializada (PostgreSQL)
CREATE MATERIALIZED VIEW orders_mexico AS
SELECT o.order_id, o.order_date, c.customer_name, o.total_amount, c.country
FROM orders o
JOIN customers c ON o.customer_id = c.customer_id
WHERE c.country = 'México'
WITH DATA;

CREATE INDEX idx_orders_mexico_date ON orders_mexico(order_date);

-- Refrescar periódicamente sin bloquear lecturas
REFRESH MATERIALIZED VIEW CONCURRENTLY orders_mexico;
```

La consulta frecuente pasa de ejecutar un join de 10M×500K a leer directamente de la vista pre-computada. El costo del join se paga una sola vez en el refresh (cron nocturno o trigger post-insert). En MySQL, el equivalente es una tabla de resumen mantenida por triggers o un job ETL.

---

### Verificación con EXPLAIN ANALYZE

Antes y después de cada optimización, siempre verificar con:

```sql
EXPLAIN (ANALYZE, BUFFERS, FORMAT TEXT)
SELECT o.order_id, o.order_date, c.customer_name, o.total_amount
FROM orders o JOIN customers c ON o.customer_id = c.customer_id
WHERE c.country = 'México';
```

Si el plan sigue mostrando `Seq Scan` tras crear los índices, ejecutar `ANALYZE customers; ANALYZE orders;` para actualizar las estadísticas del planner. El optimizer puede ignorar índices si las estadísticas no están actualizadas y considera que el full scan es más eficiente (lo cual raramente es correcto en tablas grandes).

---

## MÓDULO 4 — Versionamiento con Git

### Escenario: incorporar un commit específico de `main` sin traer todo lo demás

**Solución: `git cherry-pick`**

```bash
# 1. Identificar el hash del commit de seguridad en main
git log main --oneline
# Output: a3f9b2c fix: sanitize JWT token validation (SECURITY-441)

# 2. Estando en la rama de feature, aplicar ese commit específico
git checkout feature/new-login
git cherry-pick a3f9b2c

# 3. Si hay conflictos, resolverlos y continuar
git add .
git cherry-pick --continue

# 4. Verificar que el commit quedó aplicado correctamente
git log --oneline -5
```

### ¿Por qué cherry-pick y no merge/rebase?

| Comando | Qué trae | Cuándo usarlo |
|---------|----------|---------------|
| `git merge main` | Todos los cambios de main | Sincronización completa antes de PR |
| `git rebase main` | Todos los cambios (reescribiendo historia) | Limpiar historial antes de PR |
| `git cherry-pick <hash>` | Solo ese commit específico | Hotfix puntual sin el resto |

En este escenario, `cherry-pick` es la herramienta correcta porque:
1. Solo necesitamos el fix de seguridad, no los otros cambios de `main` que pueden estar incompletos o en conflicto con la feature.
2. Preservamos el contexto limpio de `feature/new-login` sin contaminar el historial con commits no relacionados.
3. El commit llega con su mensaje original, facilitando el tracking (ej: `SECURITY-441`), lo que es invaluable en auditorías de seguridad.

**Consideración adicional:** Si el fix de seguridad fue un merge commit (múltiples commits), usar `git cherry-pick -m 1 <hash>` especificando el parent principal, o cherry-pick de cada commit individual del fix de forma secuencial.

---

## MÓDULO 5 — Liderazgo Técnico

### Contexto
Equipo de 8 desarrolladores, 40% deuda técnica, 10 incidentes críticos en el último mes, deadline de negocio en 3 semanas, sin estándares de code review, y 2 juniors con brechas técnicas.

---

### Las 5 prioridades en las primeras 2 semanas

**1. Estabilizar la operación (Semana 1, Días 1-3)**  
Con 10 incidentes críticos en el último mes, el sangrado es inmediato. Lo primero es revisar el historial de incidentes, identificar las 2-3 causas raíz más frecuentes y parchearlas. Sin estabilidad operacional, nada más importa: no se puede construir sobre arenas movedizas.

**2. Mapear la deuda técnica real (Semana 1, Días 3-5)**  
No toda la deuda técnica es igual. Clasificar en: (a) deuda que está causando los incidentes → acción inmediata, (b) deuda que bloquea la nueva funcionalidad → planificar en el sprint, (c) deuda tolerable por ahora → backlog técnico con prioridad. El 40% de deuda técnica no significa que todo sea urgente.

**3. Establecer el proceso mínimo de code review (Semana 1)**  
Crear una plantilla de PR con 5 checkpoints no negociables: tests pasan en CI, sin secretos hardcodeados, manejo de errores adecuado, logging con nivel correcto, y sin código muerto. Un senior hace pair review con cada junior en sus PRs durante las primeras dos semanas. No se hace merge sin aprobación. Esto es innegociable desde el día uno.

**4. Planificar el entregable de 3 semanas con el equipo (Semanas 1-2)**  
Reunión de estimación honesta con todo el equipo. Descomponer la funcionalidad en MVP (lo que el negocio realmente necesita para operar) vs "nice to have". Comunicar al negocio qué se entrega en 3 semanas con calidad, y qué va en la siguiente iteración. La honestidad temprana evita el incumplimiento tardío.

**5. Plan de mentoring para juniors (Semana 2)**  
Asignar a cada junior un senior como "buddy técnico". Definir 3 objetivos de aprendizaje concretos y medibles para las próximas 4 semanas. Incluirlos activamente en code reviews como oportunidad de aprendizaje, no como cuellos de botella del proceso.

---

### Organización del equipo para velocidad y calidad simultáneas

**Track Estabilización (3 personas: 2 seniors + 1 semi-senior)**  
Dedicados exclusivamente a reducir deuda técnica crítica e incidentes. No tocan la nueva funcionalidad. Objetivo concreto: reducir de 10 a máximo 3 incidentes críticos en 4 semanas. La separación evita que la urgencia de la feature bloquee la resolución de problemas estructurales.

**Track Feature (5 personas: 1 senior + 3 semi-seniors + 2 juniors en modo aprendizaje)**  
Construyen la funcionalidad de negocio bajo el deadline. Los juniors trabajan en tareas acotadas y bien definidas (componentes aislados, UI, utilidades), con pair programming en las partes más complejas. El senior del track hace la arquitectura y el code review final, actuando como multiplicador del equipo.

Rotación mensual entre tracks para que todos entiendan el sistema completo y evitar el "síndrome de especialista único".

---

### Métricas del área

| Métrica | Objetivo | Herramienta |
|---------|----------|-------------|
| Incidentes críticos/mes | < 3 | PagerDuty / Jira |
| MTTR (tiempo medio de resolución) | < 4 horas | Datadog |
| Cobertura de tests | > 70% | JaCoCo + SonarQube |
| PRs sin code review | 0% | GitHub Branch Protection |
| Deuda técnica (SonarQube) | Reducir 10% mensual | SonarQube |
| Velocidad de entrega (story points) | Aumentar 15% en 2 meses | Jira Sprint Reports |
| Satisfacción del equipo (eNPS) | > 7/10 | Encuesta mensual anónima |

Las métricas de satisfacción del equipo son tan importantes como las técnicas: un equipo desmotivado produce más deuda técnica.

---

### Prácticas técnicas obligatorias

1. **Trunk-based development con feature flags:** ramas de vida corta (máximo 2 días), merge frecuente a main. Elimina los merges de "inferno" causados por ramas que viven semanas separadas.
2. **Definition of Done:** toda historia de usuario debe tener tests unitarios cubriendo el caso feliz y al menos un caso de error, documentación de API actualizada (OpenAPI) y code review aprobado por un senior.
3. **Zero secrets en código:** SonarQube con reglas de detección de secretos + git-secrets como pre-commit hook. Credenciales solo en vault o variables de entorno del CI/CD. Violación de esta regla bloquea el merge automáticamente.
4. **Conventional Commits:** mensajes estructurados (`feat:`, `fix:`, `refactor:`, `docs:`, `chore:`). Permite generar changelogs automáticos y hacer bisect eficiente cuando hay regresiones en producción.
5. **Postmortem sin culpas para cada incidente crítico:** documentar causa raíz, impacto en usuarios y acciones correctivas en Confluence dentro de 48 horas del incidente. El objetivo es aprender del sistema, no señalar individuos.

---

### Gestionar la presión del negocio sin comprometer la calidad

La clave es **transparencia radical sobre las opciones, no promesas vacías.**

En la primera semana, pido una reunión con el product owner y presento tres opciones con sus trade-offs reales:

- **Opción A — Entregar el 100% en 3 semanas saltando calidad:** Alto riesgo de nuevos incidentes en producción dentro de 2 semanas. El equipo ya tiene 10 incidentes recientes; agregar funcionalidad sin tests ni code review en código con 40% de deuda técnica es una apuesta que históricamente pierde.

- **Opción B (recomendada) — Entregar el 70% (MVP) en 3 semanas con calidad:** El 30% restante va en la siguiente iteración de 2 semanas. El negocio opera con la funcionalidad crítica hoy, y la funcionalidad completa llega 2 semanas después pero sin nuevos incidentes.

- **Opción C — Ampliar el plazo a 5 semanas para el 100% con calidad:** Solo si el deadline tiene flexibilidad real.

El negocio decide con información completa sobre los riesgos. Si eligen la Opción A, acepto la decisión con la condición de documentar el riesgo técnico por escrito (CYA para el equipo de tecnología). En la mayoría de los casos, cuando el negocio entiende que el 70% funcionando bien hoy supera al 100% con bugs mañana, eligen la Opción B.

La técnica de las tres opciones evita el debate abstracto sobre "calidad vs velocidad" y lo convierte en una decisión de negocio informada donde el equipo de tecnología cumple cualquier opción que se elija.

---

## Decisiones de diseño destacadas

1. **`BigDecimal` para valores monetarios:** nunca `double` o `float` para dinero. Los errores de punto flotante en primas y cánones generan inconsistencias contables que son muy difíciles de detectar y corregir en producción.

2. **`LocalDate` para vigencias:** sin problemas de timezone. Las fechas de inicio y fin de una póliza son fechas de calendario, no instantes en el tiempo. Usar `Instant` o `ZonedDateTime` introduciría complejidad innecesaria y potenciales errores en cambios de horario.

3. **Value Object `Vigencia`:** encapsula `inicio` + `fin` con validación de coherencia (`fin > inicio`) y el cálculo de meses. La lógica de renovación del período vive en el value object, no en el servicio, siguiendo el principio de Tell, Don't Ask.

4. **Interfaz para `CoreIntegrationService`:** permite mockearlo en tests unitarios sin Mockito adicional (con un stub simple), y cambiar la implementación si el CORE migra de SOAP a REST sin tocar ninguna regla de negocio. Es el Dependency Inversion Principle aplicado concretamente.

5. **`data.sql` con datos de prueba:** el reviewer puede probar todos los endpoints inmediatamente al levantar la aplicación, sin necesidad de crear datos manualmente. Los 3 casos de prueba cubren los escenarios clave: INDIVIDUAL activa, COLECTIVA con riesgos, y CANCELADA.

6. **Cascade en `@OneToMany`:** la cancelación en cascada de riesgos al cancelar una póliza se implementa en la capa de servicio (iterando y cambiando estado explícitamente), no en el cascade de JPA. Esto da trazabilidad en los logs y permite notificar al CORE por cada riesgo si es necesario.
