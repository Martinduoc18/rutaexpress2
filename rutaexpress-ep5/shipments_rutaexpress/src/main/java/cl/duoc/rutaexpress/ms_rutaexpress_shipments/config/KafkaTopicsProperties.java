package cl.duoc.rutaexpress.ms_rutaexpress_shipments.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** Nombres de tópicos Kafka (prefijo app.kafka en application.yaml). Este servicio solo PRODUCE. */
@ConfigurationProperties(prefix = "app.kafka")
public record KafkaTopicsProperties(Topics topics) {

    public record Topics(String shipmentsEvents) {}
}
