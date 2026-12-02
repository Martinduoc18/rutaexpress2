package cl.duoc.rutaexpress.ms_rutaexpress_kafkaadmin.config;

import org.apache.kafka.clients.admin.Admin;
import org.apache.kafka.clients.admin.AdminClientConfig;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.HashMap;
import java.util.Map;

/** Cliente administrativo de Kafka (AdminClient) apuntando a los brokers del docker-compose.kafka.yml. */
@Configuration
@EnableConfigurationProperties(KafkaAdminProperties.class)
public class AdminConfig {

    @Bean(destroyMethod = "close")
    public Admin kafkaAdminClient(@Value("${spring.kafka.bootstrap-servers}") String bootstrapServers,
                                  KafkaAdminProperties props) {
        Map<String, Object> cfg = new HashMap<>();
        cfg.put(AdminClientConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers);
        cfg.put(AdminClientConfig.REQUEST_TIMEOUT_MS_CONFIG, (int) props.timeoutMs());
        cfg.put(AdminClientConfig.DEFAULT_API_TIMEOUT_MS_CONFIG, (int) props.timeoutMs() + 5_000);
        cfg.put(AdminClientConfig.CLIENT_ID_CONFIG, "rutaexpress-kafkaadmin");
        return Admin.create(cfg);
    }
}
