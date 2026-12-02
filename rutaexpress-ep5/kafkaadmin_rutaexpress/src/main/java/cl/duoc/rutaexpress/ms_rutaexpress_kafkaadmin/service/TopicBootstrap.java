package cl.duoc.rutaexpress.ms_rutaexpress_kafkaadmin.service;

import cl.duoc.rutaexpress.ms_rutaexpress_kafkaadmin.config.KafkaAdminProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Al arrancar, crea (de forma idempotente) los tópicos definidos en application.yaml
 * (app.admin.topics): particiones, factor de replicación, retención y cleanup policy.
 * Si Kafka no está disponible solo registra el error; el administrador sigue vivo y se pueden
 * crear los tópicos después por la API REST.
 */
@Component
@ConditionalOnProperty(name = "app.admin.create-topics-on-startup", havingValue = "true", matchIfMissing = true)
public class TopicBootstrap implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(TopicBootstrap.class);

    private final KafkaAdminService service;
    private final KafkaAdminProperties props;

    public TopicBootstrap(KafkaAdminService service, KafkaAdminProperties props) {
        this.service = service;
        this.props = props;
    }

    @Override
    public void run(ApplicationArguments args) {
        for (KafkaAdminProperties.TopicDefinition definition : props.topics()) {
            try {
                service.createTopicIfMissing(definition);
            } catch (RuntimeException ex) {
                log.error("No se pudo crear el tópico '{}' al arrancar: {}", definition.name(), ex.getMessage());
            }
        }
    }
}
