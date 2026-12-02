package cl.duoc.rutaexpress.ms_rutaexpress_notify.messaging;

import cl.duoc.rutaexpress.ms_rutaexpress_notify.messaging.consumer.kafka.ShipmentKafkaAuditConsumer;
import cl.duoc.rutaexpress.ms_rutaexpress_notify.messaging.event.ShipmentEvent;
import cl.duoc.rutaexpress.ms_rutaexpress_notify.messaging.support.NonRecoverableMessageException;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ShipmentKafkaAuditConsumerTest {

    private final ShipmentKafkaAuditConsumer consumer = new ShipmentKafkaAuditConsumer();

    private ShipmentEvent event(String tracking) {
        return new ShipmentEvent("SHIPMENT_CREATED", 1L, tracking, "a@b.cl", "Calle 1", "PENDIENTE", Instant.now());
    }

    @Test
    void eventoValidoSeProcesaSinError() {
        assertDoesNotThrow(() -> consumer.audit(event("TRK-1"), 0, 10L));
    }

    @Test
    void eventoSinTrackingEsNoRecuperableYVaALaDlt() {
        assertThrows(NonRecoverableMessageException.class, () -> consumer.audit(event(" "), 0, 11L));
    }

    @Test
    void registroVacioSeIgnora() {
        assertDoesNotThrow(() -> consumer.audit(null, 0, 12L));
    }
}
