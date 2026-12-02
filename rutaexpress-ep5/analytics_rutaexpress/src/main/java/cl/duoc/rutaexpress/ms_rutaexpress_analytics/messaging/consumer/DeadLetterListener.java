package cl.duoc.rutaexpress.ms_rutaexpress_analytics.messaging.consumer;

import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.common.header.Header;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;

/** Registra en logs (ERROR) todo mensaje que llega a una DLT, equivalente al DeadLetterConsumer de RabbitMQ. */
@Component
public class DeadLetterListener {

    private static final Logger log = LoggerFactory.getLogger(DeadLetterListener.class);

    @KafkaListener(topics = {"${app.kafka.topics.shipments-events}.DLT", "${app.kafka.topics.catalog-events}.DLT"},
            groupId = "${app.kafka.groups.dlt}",
            containerFactory = "dltFactory")
    public void onDeadLetter(ConsumerRecord<String, String> record) {
        log.error("[DLT {}] origen={} causa='{}' key={} payload={}",
                record.topic(),
                header(record, KafkaHeaders.DLT_ORIGINAL_TOPIC),
                header(record, KafkaHeaders.DLT_EXCEPTION_MESSAGE),
                record.key(),
                record.value());
    }

    private static String header(ConsumerRecord<?, ?> record, String name) {
        Header header = record.headers().lastHeader(name);
        return header == null ? "n/a" : new String(header.value(), StandardCharsets.UTF_8);
    }
}
