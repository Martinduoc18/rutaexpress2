# infra_rutaexpress

Archivos Docker Compose del proyecto RutaExpress.

| Archivo | Qué levanta | Accesos |
|---|---|---|
| `docker-compose.rabbitmq.yml` | Clúster RabbitMQ de 2 nodos | AMQP `5672` / `5673`, paneles `15672` / `15673` (guest/guest) |
| `docker-compose.kafka.yml` | Zookeeper + 3 brokers Kafka | `localhost:9092,9093,9094` |
| `docker-compose.kafka-ui.yml` | Kafka-UI | http://localhost:8090 |
| `docker-compose.rabbitmq-single.yml` | RabbitMQ de un solo nodo (el de la EP3) | `5672`, `15672` |

Orden: primero `docker-compose.kafka.yml`, después `docker-compose.kafka-ui.yml` (usa su red).
