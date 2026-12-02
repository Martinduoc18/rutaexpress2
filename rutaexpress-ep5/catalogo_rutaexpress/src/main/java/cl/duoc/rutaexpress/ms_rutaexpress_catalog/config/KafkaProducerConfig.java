package cl.duoc.rutaexpress.ms_rutaexpress_catalog.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * Configuración Kafka del catálogo (productor). El cliente se define en application.yaml
 * (spring.kafka.producer) y Spring Boot crea el KafkaTemplate.
 * La auditoría por RabbitMQ (CatalogEventProducer / CatalogAuditConsumer) no se modifica.
 */
@Configuration
@EnableConfigurationProperties(KafkaTopicsProperties.class)
public class KafkaProducerConfig {
}
