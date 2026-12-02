package cl.duoc.rutaexpress.ms_rutaexpress_analytics.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** Tópicos, consumer groups y parámetros del cliente Kafka (prefijo app.kafka en application.yaml). */
@ConfigurationProperties(prefix = "app.kafka")
public record KafkaAppProperties(Topics topics, Groups groups, Consumer consumer, Retry retry) {

    public record Topics(String shipmentsEvents, String catalogEvents) {}

    public record Groups(String analytics, String dlt) {}

    public record Consumer(int maxPollRecords, int sessionTimeoutMs, int shipmentsConcurrency, int catalogConcurrency) {}

    public record Retry(int maxAttempts, long initialIntervalMs, double multiplier) {}
}
