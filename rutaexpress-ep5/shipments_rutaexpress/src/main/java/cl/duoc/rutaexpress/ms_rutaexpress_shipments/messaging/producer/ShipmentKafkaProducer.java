package cl.duoc.rutaexpress.ms_rutaexpress_shipments.messaging.producer;

import cl.duoc.rutaexpress.ms_rutaexpress_shipments.config.KafkaTopicsProperties;
import cl.duoc.rutaexpress.ms_rutaexpress_shipments.dto.ShipmentDTO;
import cl.duoc.rutaexpress.ms_rutaexpress_shipments.messaging.event.ShipmentEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.time.Instant;

/**
 * Productor Kafka de eventos de envío hacia el tópico rutaexpress.shipments.events.
 *
 *  - key = trackingNumber: todos los eventos de un mismo envío caen en la misma partición
 *    y por tanto se consumen en orden.
 *  - Si Kafka no está disponible solo se registra el error: guardar el envío nunca falla.
 */
@Component
public class ShipmentKafkaProducer {

    private static final Logger log = LoggerFactory.getLogger(ShipmentKafkaProducer.class);

    private final KafkaTemplate<String, ShipmentEvent> kafkaTemplate;
    private final KafkaTopicsProperties props;

    public ShipmentKafkaProducer(KafkaTemplate<String, ShipmentEvent> kafkaTemplate, KafkaTopicsProperties props) {
        this.kafkaTemplate = kafkaTemplate;
        this.props = props;
    }

    public void publish(String eventType, ShipmentDTO shipment) {
        ShipmentEvent event = new ShipmentEvent(eventType, shipment.getId(), shipment.getTrackingNumber(),
                shipment.getSenderEmail(), shipment.getRecipientAddress(), shipment.getStatus(), Instant.now());
        String topic = props.topics().shipmentsEvents();
        try {
            kafkaTemplate.send(topic, event.trackingNumber(), event).whenComplete((result, ex) -> {
                if (ex != null) {
                    log.error("Kafka: no se pudo publicar {} (tracking={}): {}",
                            eventType, event.trackingNumber(), ex.getMessage());
                } else if (result != null) {
                    log.info("Kafka: {} publicado en {}-{}@{} (tracking={})", eventType,
                            result.getRecordMetadata().topic(), result.getRecordMetadata().partition(),
                            result.getRecordMetadata().offset(), event.trackingNumber());
                }
            });
        } catch (RuntimeException ex) {
            log.error("Kafka no disponible, el envío se guardó igual (evento {}, tracking={}): {}",
                    eventType, event.trackingNumber(), ex.getMessage());
        }
    }
}
