package cl.duoc.rutaexpress.ms_rutaexpress_catalog.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** Nombres de tópicos Kafka (prefijo app.kafka en application.yaml). Este servicio solo PRODUCE en Kafka. */
@ConfigurationProperties(prefix = "app.kafka")
public record KafkaTopicsProperties(Topics topics) {

    public record Topics(String catalogEvents) {}
}
