package cl.duoc.rutaexpress.ms_rutaexpress_notify.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** Tópicos, consumer group y parámetros del cliente Kafka (prefijo app.kafka en application.yaml). */
@ConfigurationProperties(prefix = "app.kafka")
public record KafkaAppProperties(Topics topics, Groups groups, Consumer consumer, Retry retry) {

    public record Topics(String shipmentsEvents) {}

    public record Groups(String notifications) {}

    public record Consumer(int maxPollRecords, int sessionTimeoutMs, int concurrency) {}

    public record Retry(int maxAttempts, long initialIntervalMs, double multiplier) {}
}
