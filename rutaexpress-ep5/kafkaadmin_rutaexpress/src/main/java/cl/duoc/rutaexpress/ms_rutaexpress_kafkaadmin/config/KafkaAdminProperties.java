package cl.duoc.rutaexpress.ms_rutaexpress_kafkaadmin.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;
import java.util.Map;

/** Configuración del administrador (prefijo app.admin en application.yaml). */
@ConfigurationProperties(prefix = "app.admin")
public record KafkaAdminProperties(
        long timeoutMs,
        boolean createTopicsOnStartup,
        List<String> reservedPrefixes,
        List<TopicDefinition> topics) {

    public KafkaAdminProperties {
        timeoutMs = timeoutMs <= 0 ? 10_000L : timeoutMs;
        reservedPrefixes = reservedPrefixes == null ? List.of("__") : List.copyOf(reservedPrefixes);
        topics = topics == null ? List.of() : List.copyOf(topics);
    }

    /** Un tópico del sistema: nombre, particiones, factor de replicación y configs (retención, cleanup.policy...). */
    public record TopicDefinition(String name, int partitions, int replicationFactor, Map<String, String> configs) {

        public TopicDefinition {
            configs = configs == null ? Map.of() : Map.copyOf(configs);
        }
    }
}
