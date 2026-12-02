# RutaExpress – EP5 (Kafka + RabbitMQ)

La EP5 agrega **Kafka** (streaming y analítica) **sin tocar** la mensajería RabbitMQ de la EP3.
Un repo de GitHub por carpeta.

## Estructura

| Carpeta | Puerto | Rol en la EP5 | Estado |
|---|---|---|---|
| `bff_rutaexpress` | 8080 | Puerta de entrada, valida JWT. Nuevo: CORS para Angular (4200), `POST /catalog` y `GET /analytics/summary` | modificado |
| `shipments_rutaexpress` | 8081 | **Productor Kafka** → `rutaexpress.shipments.events` (+ Rabbit como antes) | modificado |
| `catalogo_rutaexpress` | 8082 | **Productor Kafka** → `rutaexpress.catalog.events` (+ Rabbit como antes) | modificado |
| `rabbitadmin_rutaexpress` | 8083 | Administrador RabbitMQ | sin cambios |
| `ms-rutaexpress-notify` | 8084 | Consumidor Rabbit (3 flujos) **+ 2º consumer group Kafka** `notify-kafka-group` | modificado |
| `kafkaadmin_rutaexpress` | 8085 | **NUEVO** Administrador Kafka: tópicos, configs, consumer groups | nuevo |
| `analytics_rutaexpress` | 8086 | **NUEVO** Consumidor Kafka de ambos tópicos (`analytics-group`) | nuevo |
| `infra_rutaexpress` | – | **NUEVO** Compose: RabbitMQ (clúster), Kafka (Zookeeper + 3 brokers), Kafka-UI | nuevo |
| `frontend_rutaexpress` | 4200 | **NUEVO** Angular 17 con login Microsoft Entra ID (MSAL) y JWT en cada llamada al BFF | nuevo |

## Por qué RabbitMQ *y* Kafka (justificación del diseño)

| | RabbitMQ (EP3) | Kafka (EP5) |
|---|---|---|
| Qué viaja | **Comandos**: "genera esta etiqueta", "envía este email" | **Eventos**: "se creó el envío X", "cambió a EN_RUTA" |
| Consumo | Una cola, un consumidor; el mensaje se borra al consumirse | Log persistente: varios consumer groups leen lo mismo y se puede releer (retención) |
| Uso aquí | Acciones operativas con DLQ | Analítica, auditoría y métricas |

Los dos conviven en el mismo servicio: `ShipmentService` llama primero al productor Rabbit (igual que antes)
y luego al productor Kafka. Si Kafka está caído solo se registra un error: **guardar el envío nunca falla**
(`max.block.ms=3000` evita que la petición HTTP se quede esperando).

## Tópicos (los crea `kafkaadmin` al arrancar, según `application.yaml`)

| Tópico | Particiones | RF | cleanup.policy | Retención | Key | Por qué |
|---|---|---|---|---|---|---|
| `rutaexpress.shipments.events` | 3 | 3 | `delete` | 7 días | `trackingNumber` | Hechos históricos; la key mantiene el orden por envío; 3 particiones = hasta 3 consumidores en paralelo |
| `rutaexpress.catalog.events` | 2 | 3 | `compact,delete` | 30 días | `itemId` | Se conserva el último evento por servicio del catálogo |
| `*.shipments.events.DLT` / `*.catalog.events.DLT` | 1 | 3 | `delete` | 14 días | – | Mensajes fallidos para revisión |

`min.insync.replicas=2` + `acks=all` + idempotencia: se tolera la caída de 1 broker sin perder escrituras.

## Consumer groups

- `analytics-group` (analytics): consume **ambos** tópicos. `concurrency=3` en envíos (una hebra por partición).
  Si levantas una 2ª instancia (`--server.port=8087`) el group **reparte** las particiones (rebalanceo cooperativo).
- `notify-kafka-group` (notify): lee el mismo tópico de envíos de forma independiente → **cada group recibe todos los eventos**.
- `analytics-dlt-group` (analytics): lee las `.DLT` y las registra en logs (equivale al `DeadLetterConsumer` de Rabbit).

## Manejo de errores (consumidores)

1. JSON roto → `ErrorHandlingDeserializer` → directo a `<tópico>.DLT` (no detiene al consumidor).
2. Payload inválido (sin `trackingNumber`, precio negativo...) → `NonRecoverableEventException` → directo a la DLT.
3. Error recuperable → 3 reintentos con backoff exponencial (1 s, 2 s, 4 s) → DLT.
4. Todo queda en logs (`WARN` por intento, `ERROR` al enviar a DLT y en el `DeadLetterListener`).

## Cómo ejecutar

```bash
# 1) Infraestructura (carpeta infra_rutaexpress)
docker compose -f docker-compose.rabbitmq.yml up -d
docker compose -f docker-compose.kafka.yml up -d
docker compose -f docker-compose.kafka-ui.yml up -d      # http://localhost:8090 -> deben verse 3 brokers

# 2) Microservicios (cada uno, con AZURE_TENANT_ID definido). Orden:
#    kafkaadmin (crea los tópicos) -> notify (declara colas Rabbit) -> analytics -> shipments -> catalogo -> bff
./mvnw spring-boot:run

# 3) Frontend (carpeta frontend_rutaexpress; primero configura environment.ts, ver su README)
npm install && npm start       # http://localhost:4200
```

Pruebas: `./mvnw test` en cada carpeta (no necesitan Kafka ni RabbitMQ: usan el perfil `test`).

## API del administrador Kafka (requiere `Authorization: Bearer <JWT>`)

```
POST   /api/v1/kafka/topics                    {"name":"demo.topic","partitions":2,"replicationFactor":3,"configs":{"retention.ms":"60000","cleanup.policy":"delete"}}
GET    /api/v1/kafka/topics
GET    /api/v1/kafka/topics/rutaexpress.shipments.events      (particiones, líder, ISR, configs)
PUT    /api/v1/kafka/topics/demo.topic/config                 {"configs":{"retention.ms":"120000"}}   (valor vacío = restablecer)
PUT    /api/v1/kafka/topics/demo.topic/partitions             {"totalPartitions":4}                   (solo aumentar)
DELETE /api/v1/kafka/topics/demo.topic
GET    /api/v1/kafka/consumer-groups
GET    /api/v1/kafka/consumer-groups/analytics-group          (miembros, asignación, lag por partición)
DELETE /api/v1/kafka/consumer-groups/{id}                     (solo si no tiene miembros)
```
Errores: 400 (validación, nombre reservado `__`, RF mayor que brokers vivos), 404 (no existe), 409 (ya existe / group con miembros), 503 (Kafka caído).

Resumen de analítica: `GET http://localhost:8086/api/v1/analytics/summary` (JWT).

## Guion de demostración

0. **Frontend:** entra a http://localhost:4200, inicia sesión con Microsoft y crea un envío desde *Envíos*; avánzalo con los botones. Los pasos siguientes muestran lo que ocurre detrás (también se puede llamar a la API con JWT).
1. **Flujo real:** `POST /api/shipments` con JWT → logs de Rabbit (ticket + etiqueta, como en la EP3) **y** `Kafka: SHIPMENT_CREATED publicado en rutaexpress.shipments.events-N@M`. En analytics: `ANALÍTICA envío ...`; en notify: `KAFKA auditoría envío ...`. `PUT /api/shipments/{id}/status?status=EN_RUTA` → email por Rabbit + evento Kafka.
2. **Dos groups:** en Kafka-UI → Consumers: `analytics-group` y `notify-kafka-group`, ambos con lag 0.
3. **Balanceo:** levanta otra instancia de analytics (`SERVER_PORT=8087 ./mvnw spring-boot:run`) y mira cómo se reparten las particiones en `GET /consumer-groups/analytics-group`.
4. **DLT por JSON roto:** en Kafka-UI → Topic `rutaexpress.shipments.events` → *Produce message*, value `esto no es json` → aparece en `.DLT` y en el log `[DLT ...]`.
5. **DLT por payload inválido:** value
   `{"eventType":"SHIPMENT_CREATED","shipmentId":1,"trackingNumber":"","senderEmail":"a@b.cl","recipientAddress":"Calle 1","status":"PENDIENTE"}` → sin reintentos, directo a la DLT.
6. **Administración:** `PUT /topics/demo.topic/config` cambiando `retention.ms` y verlo en Kafka-UI; `GET /consumer-groups/analytics-group` mostrando el lag.
7. **Rabbit intacto:** los pasos 1–5 de `README-EP3.md` siguen funcionando igual.

## Mapa contra la rúbrica

| Indicador | Dónde |
|---|---|
| Config del cliente Kafka | `spring.kafka.*` en shipments/catalogo; `KafkaConsumerConfig` en analytics y notify (bootstrap, serializers, groups, acks, idempotencia, assignor, timeouts) |
| Productores + DTO | `ShipmentKafkaProducer`, `CatalogKafkaProducer` (records `ShipmentEvent`, `CatalogItemEvent`, `JsonSerializer`) |
| Consumidores `@KafkaListener` | `ShipmentEventsListener`, `CatalogEventsListener`, `DeadLetterListener`, `ShipmentKafkaAuditConsumer`; lógica separada en `AnalyticsService` |
| Manejo de errores | `DefaultErrorHandler` + `DeadLetterPublishingRecoverer` + backoff + validación de payload + logs |
| Parámetros de tópicos | `app.admin.topics` en `kafkaadmin_rutaexpress/.../application.yaml` |
| Consumer groups | `analytics-group`, `notify-kafka-group`, `analytics-dlt-group` |
| Microservicio administrador | `kafkaadmin_rutaexpress` (tópicos, configs, groups, lag) |
| docker-compose | `infra_rutaexpress/` (Rabbit clúster, Kafka + Zookeeper + 3 brokers, Kafka-UI) |

## Pendientes (fuera de la rúbrica Kafka, pero listados en las instrucciones)

- **BD cloud**: shipments y catalog siguen en H2 en memoria.
- **Frontend sin compilar**: el entorno donde se generó no tenía red; ejecuta `npm install && npm run build` y `npm test` para confirmar.
- El frontend necesita **tus datos del IDaaS** (`tenantId`, `clientId`) en `src/environments/environment.ts`.
- `docker-compose.rabbitmq.yml` (clúster de 2 nodos) es nuevo: pruébalo con `rabbitmqctl cluster_status`.
