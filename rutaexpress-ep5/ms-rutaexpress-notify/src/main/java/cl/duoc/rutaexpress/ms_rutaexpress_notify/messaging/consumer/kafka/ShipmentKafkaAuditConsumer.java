package cl.duoc.rutaexpress.ms_rutaexpress_notify.messaging.consumer.kafka;

import cl.duoc.rutaexpress.ms_rutaexpress_notify.messaging.event.ShipmentEvent;
import cl.duoc.rutaexpress.ms_rutaexpress_notify.messaging.support.NonRecoverableMessageException;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/**
 * Consumidor Kafka de notify: auditoría de los eventos de envío (group notify-kafka-group).
 *
 * Es un SEGUNDO consumer group sobre el mismo tópico que usa analytics (analytics-group):
 * cada group recibe todos los eventos; dentro de un mismo group las particiones se reparten
 * entre las instancias. Los consumidores RabbitMQ de notify no se modifican.
 */
@Component
public class ShipmentKafkaAuditConsumer {

    private static final Logger log = LoggerFactory.getLogger(ShipmentKafkaAuditConsumer.class);

    @KafkaListener(topics = "${app.kafka.topics.shipments-events}",
            groupId = "${app.kafka.groups.notifications}",
            containerFactory = "shipmentKafkaFactory")
    public void consume(ConsumerRecord<String, ShipmentEvent> record) {
        audit(record.value(), record.partition(), record.offset());
    }

    void audit(ShipmentEvent event, int partition, long offset) {
        if (event == null) {
            log.debug("Kafka: registro vacío ignorado (partición {}, offset {})", partition, offset);
            return;
        }
        if (event.trackingNumber() == null || event.trackingNumber().isBlank()) {
            throw new NonRecoverableMessageException("Evento de envío sin trackingNumber: " + event);
        }
        log.info("KAFKA auditoría envío {}: {} estado={} (partición {}, offset {})",
                event.trackingNumber(), event.eventType(), event.status(), partition, offset);
    }
}
