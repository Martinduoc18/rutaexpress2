package cl.duoc.rutaexpress.ms_rutaexpress_shipments.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * Configuración Kafka del microservicio de envíos (productor).
 *
 * El cliente (bootstrap servers, serializers, acks, idempotencia, timeouts) se define en
 * application.yaml bajo spring.kafka.producer; Spring Boot crea el KafkaTemplate.
 * Esta clase solo registra las propiedades con los nombres de los tópicos.
 *
 * Kafka convive con RabbitMQ: los comandos asíncronos a notify siguen yendo por RabbitMQ
 * (ShipmentEventProducer) y los EVENTOS de dominio para analítica van por Kafka (ShipmentKafkaProducer).
 */
@Configuration
@EnableConfigurationProperties(KafkaTopicsProperties.class)
public class KafkaProducerConfig {
}
