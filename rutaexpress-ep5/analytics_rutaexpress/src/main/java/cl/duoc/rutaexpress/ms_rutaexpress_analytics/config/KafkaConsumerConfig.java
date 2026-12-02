package cl.duoc.rutaexpress.ms_rutaexpress_analytics.config;

import cl.duoc.rutaexpress.ms_rutaexpress_analytics.messaging.event.CatalogItemEvent;
import cl.duoc.rutaexpress.ms_rutaexpress_analytics.messaging.event.ShipmentEvent;
import cl.duoc.rutaexpress.ms_rutaexpress_analytics.messaging.support.NonRecoverableEventException;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.CooperativeStickyAssignor;
import org.apache.kafka.common.TopicPartition;
import org.apache.kafka.common.serialization.ByteArraySerializer;
import org.apache.kafka.common.serialization.Serializer;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.apache.kafka.common.serialization.StringSerializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.ContainerProperties;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.kafka.listener.RetryListener;
import org.springframework.kafka.support.ExponentialBackOffWithMaxRetries;
import org.springframework.kafka.support.serializer.DelegatingByTypeSerializer;
import org.springframework.kafka.support.serializer.ErrorHandlingDeserializer;
import org.springframework.kafka.support.serializer.JsonDeserializer;
import org.springframework.kafka.support.serializer.JsonSerializer;
import org.springframework.util.backoff.FixedBackOff;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Configuración completa del cliente Kafka del consumidor de analítica.
 *
 *  - bootstrap servers: los 3 brokers del docker-compose.kafka.yml.
 *  - Una ConsumerFactory por tipo de evento (ShipmentEvent, CatalogItemEvent) con
 *    ErrorHandlingDeserializer + JsonDeserializer: DTO tipados y un JSON roto no detiene al consumidor.
 *  - Commit manual por registro (enable.auto.commit=false + AckMode.RECORD) y rebalanceo cooperativo.
 *  - concurrency = particiones del tópico: cada hebra es un consumidor del mismo group.
 *  - Errores: reintentos con backoff exponencial y, al agotarse, publicación en <tópico>.DLT.
 */
@Configuration
@EnableConfigurationProperties(KafkaAppProperties.class)
public class KafkaConsumerConfig {

    private static final Logger log = LoggerFactory.getLogger(KafkaConsumerConfig.class);

    private final KafkaAppProperties props;
    private final String bootstrapServers;
    private final boolean autoStartup;

    public KafkaConsumerConfig(KafkaAppProperties props,
                               @Value("${spring.kafka.bootstrap-servers}") String bootstrapServers,
                               @Value("${spring.kafka.listener.auto-startup:true}") boolean autoStartup) {
        this.props = props;
        this.bootstrapServers = bootstrapServers;
        this.autoStartup = autoStartup;
    }

    // ------------------------------------------------------------------ cliente

    private Map<String, Object> baseConsumerConfig() {
        Map<String, Object> cfg = new HashMap<>();
        cfg.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers);
        cfg.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");           // un group nuevo lee desde el inicio
        cfg.put(ConsumerConfig.ENABLE_AUTO_COMMIT_CONFIG, false);              // commit lo hace el contenedor
        cfg.put(ConsumerConfig.MAX_POLL_RECORDS_CONFIG, props.consumer().maxPollRecords());
        cfg.put(ConsumerConfig.SESSION_TIMEOUT_MS_CONFIG, props.consumer().sessionTimeoutMs());
        cfg.put(ConsumerConfig.PARTITION_ASSIGNMENT_STRATEGY_CONFIG, CooperativeStickyAssignor.class.getName());
        return cfg;
    }

    private <T> ConsumerFactory<String, T> jsonConsumerFactory(Class<T> type) {
        Map<String, Object> cfg = baseConsumerConfig();
        cfg.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
        cfg.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, ErrorHandlingDeserializer.class);
        cfg.put(ErrorHandlingDeserializer.VALUE_DESERIALIZER_CLASS, JsonDeserializer.class);
        cfg.put(JsonDeserializer.VALUE_DEFAULT_TYPE, type.getName());
        cfg.put(JsonDeserializer.USE_TYPE_HEADERS, false);   // el tipo lo define este servicio, no el productor
        return new DefaultKafkaConsumerFactory<>(cfg);
    }

    private <T> ConcurrentKafkaListenerContainerFactory<String, T> containerFactory(
            ConsumerFactory<String, T> consumerFactory, int concurrency, DefaultErrorHandler errorHandler) {
        ConcurrentKafkaListenerContainerFactory<String, T> factory = new ConcurrentKafkaListenerContainerFactory<>();
        factory.setConsumerFactory(consumerFactory);
        factory.setConcurrency(concurrency);
        factory.setCommonErrorHandler(errorHandler);
        factory.setAutoStartup(autoStartup);
        factory.getContainerProperties().setAckMode(ContainerProperties.AckMode.RECORD);
        return factory;
    }

    @Bean(name = "shipmentFactory")
    public ConcurrentKafkaListenerContainerFactory<String, ShipmentEvent> shipmentFactory(
            DefaultErrorHandler kafkaErrorHandler) {
        return containerFactory(jsonConsumerFactory(ShipmentEvent.class),
                props.consumer().shipmentsConcurrency(), kafkaErrorHandler);
    }

    @Bean(name = "catalogFactory")
    public ConcurrentKafkaListenerContainerFactory<String, CatalogItemEvent> catalogFactory(
            DefaultErrorHandler kafkaErrorHandler) {
        return containerFactory(jsonConsumerFactory(CatalogItemEvent.class),
                props.consumer().catalogConcurrency(), kafkaErrorHandler);
    }

    /** Factory de texto para leer las DLT (el payload puede ser JSON válido o bytes ilegibles). */
    @Bean(name = "dltFactory")
    public ConcurrentKafkaListenerContainerFactory<String, String> dltFactory() {
        Map<String, Object> cfg = baseConsumerConfig();
        cfg.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
        cfg.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
        // Sin reintentos: si falla el log de una DLT no se re-publica (evita bucles)
        return containerFactory(new DefaultKafkaConsumerFactory<>(cfg), 1,
                new DefaultErrorHandler(new FixedBackOff(0L, 0L)));
    }

    // ------------------------------------------------------------------ manejo de errores / DLT

    @Bean
    public KafkaTemplate<String, Object> dltKafkaTemplate() {
        Map<String, Object> cfg = new HashMap<>();
        cfg.put("bootstrap.servers", bootstrapServers);
        cfg.put("acks", "all");
        cfg.put("max.block.ms", 3000);
        Map<Class<?>, Serializer<?>> delegates = new LinkedHashMap<>();
        delegates.put(byte[].class, new ByteArraySerializer());   // mensajes que no se pudieron deserializar
        delegates.put(Object.class, new JsonSerializer<>());      // eventos válidos cuyo procesamiento falló
        return new KafkaTemplate<>(new DefaultKafkaProducerFactory<String, Object>(
                cfg, new StringSerializer(), new DelegatingByTypeSerializer(delegates, true)));
    }

    @Bean
    public DefaultErrorHandler kafkaErrorHandler(KafkaTemplate<String, Object> dltKafkaTemplate) {
        DeadLetterPublishingRecoverer recoverer = new DeadLetterPublishingRecoverer(dltKafkaTemplate,
                (record, ex) -> new TopicPartition(record.topic() + ".DLT", -1));   // -1: el productor elige partición

        ExponentialBackOffWithMaxRetries backOff = new ExponentialBackOffWithMaxRetries(props.retry().maxAttempts());
        backOff.setInitialInterval(props.retry().initialIntervalMs());
        backOff.setMultiplier(props.retry().multiplier());
        backOff.setMaxInterval(10_000L);

        DefaultErrorHandler handler = new DefaultErrorHandler(recoverer, backOff);
        // Payload inválido: reintentar no lo arregla, directo a la DLT
        handler.addNotRetryableExceptions(NonRecoverableEventException.class, IllegalArgumentException.class);
        handler.setRetryListeners(new RetryListener() {
            @Override
            public void failedDelivery(ConsumerRecord<?, ?> record, Exception ex, int deliveryAttempt) {
                log.warn("[Kafka {}-{}@{}] intento {} falló: {}", record.topic(), record.partition(),
                        record.offset(), deliveryAttempt, ex.getMessage());
            }

            @Override
            public void recovered(ConsumerRecord<?, ?> record, Exception ex) {
                log.error("[Kafka {}-{}@{}] enviado a {}.DLT: {}", record.topic(), record.partition(),
                        record.offset(), record.topic(), ex.getMessage());
            }
        });
        return handler;
    }
}
