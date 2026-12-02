package cl.duoc.rutaexpress.ms_rutaexpress_catalog.messaging.producer;

import cl.duoc.rutaexpress.ms_rutaexpress_catalog.config.KafkaTopicsProperties;
import cl.duoc.rutaexpress.ms_rutaexpress_catalog.dto.CatalogItemDTO;
import cl.duoc.rutaexpress.ms_rutaexpress_catalog.messaging.event.CatalogItemEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.time.Instant;

/**
 * Productor Kafka de eventos del catálogo hacia rutaexpress.catalog.events.
 *
 *  - key = itemId: el tópico usa cleanup.policy=compact,delete, así Kafka conserva el último
 *    evento de cada servicio del catálogo.
 *  - Si Kafka no está disponible solo se registra el error: guardar el servicio nunca falla.
 */
@Component
public class CatalogKafkaProducer {

    private static final Logger log = LoggerFactory.getLogger(CatalogKafkaProducer.class);

    private final KafkaTemplate<String, CatalogItemEvent> kafkaTemplate;
    private final KafkaTopicsProperties props;

    public CatalogKafkaProducer(KafkaTemplate<String, CatalogItemEvent> kafkaTemplate, KafkaTopicsProperties props) {
        this.kafkaTemplate = kafkaTemplate;
        this.props = props;
    }

    public void publishCreated(CatalogItemDTO item) {
        CatalogItemEvent event = new CatalogItemEvent(CatalogItemEvent.CREATED, item.getId(),
                item.getServiceName(), item.getBasePrice(), item.getAvailableCapacity(), Instant.now());
        String topic = props.topics().catalogEvents();
        String key = String.valueOf(event.itemId());
        try {
            kafkaTemplate.send(topic, key, event).whenComplete((result, ex) -> {
                if (ex != null) {
                    log.error("Kafka: no se pudo publicar {} (itemId={}): {}",
                            event.eventType(), event.itemId(), ex.getMessage());
                } else if (result != null) {
                    log.info("Kafka: {} publicado en {}-{}@{} (itemId={})", event.eventType(),
                            result.getRecordMetadata().topic(), result.getRecordMetadata().partition(),
                            result.getRecordMetadata().offset(), event.itemId());
                }
            });
        } catch (RuntimeException ex) {
            log.error("Kafka no disponible, el servicio se guardó igual (itemId={}): {}", event.itemId(), ex.getMessage());
        }
    }
}
