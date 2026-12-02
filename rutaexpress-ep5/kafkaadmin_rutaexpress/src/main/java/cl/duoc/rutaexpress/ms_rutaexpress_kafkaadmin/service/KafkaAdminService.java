package cl.duoc.rutaexpress.ms_rutaexpress_kafkaadmin.service;

import cl.duoc.rutaexpress.ms_rutaexpress_kafkaadmin.config.KafkaAdminProperties;
import cl.duoc.rutaexpress.ms_rutaexpress_kafkaadmin.dto.ConsumerGroupInfoDTO;
import cl.duoc.rutaexpress.ms_rutaexpress_kafkaadmin.dto.ConsumerGroupSummaryDTO;
import cl.duoc.rutaexpress.ms_rutaexpress_kafkaadmin.dto.TopicInfoDTO;
import cl.duoc.rutaexpress.ms_rutaexpress_kafkaadmin.dto.TopicRequestDTO;
import cl.duoc.rutaexpress.ms_rutaexpress_kafkaadmin.exception.InvalidKafkaRequestException;
import cl.duoc.rutaexpress.ms_rutaexpress_kafkaadmin.exception.KafkaUnavailableException;
import cl.duoc.rutaexpress.ms_rutaexpress_kafkaadmin.exception.ResourceNotFoundException;
import org.apache.kafka.clients.admin.Admin;
import org.apache.kafka.clients.admin.AlterConfigOp;
import org.apache.kafka.clients.admin.Config;
import org.apache.kafka.clients.admin.ConfigEntry;
import org.apache.kafka.clients.admin.ConsumerGroupDescription;
import org.apache.kafka.clients.admin.ConsumerGroupListing;
import org.apache.kafka.clients.admin.ListOffsetsResult;
import org.apache.kafka.clients.admin.MemberDescription;
import org.apache.kafka.clients.admin.NewPartitions;
import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.clients.admin.OffsetSpec;
import org.apache.kafka.clients.admin.TopicDescription;
import org.apache.kafka.clients.consumer.OffsetAndMetadata;
import org.apache.kafka.common.KafkaFuture;
import org.apache.kafka.common.Node;
import org.apache.kafka.common.TopicPartition;
import org.apache.kafka.common.TopicPartitionInfo;
import org.apache.kafka.common.config.ConfigResource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/**
 * Capa de gestión sobre Kafka usando el AdminClient: tópicos (crear, listar, describir, alterar
 * configuración, ampliar particiones, eliminar) y consumer groups (listar, describir con lag, eliminar).
 *
 * Los errores del clúster (tópico inexistente, ya existente, replicación inválida...) se propagan como
 * las excepciones de Kafka y GlobalExceptionHandler las traduce a 404/409/400/503.
 */
@Service
public class KafkaAdminService {

    private static final Logger log = LoggerFactory.getLogger(KafkaAdminService.class);

    /** Configuraciones que siempre se muestran al describir un tópico (además de las que tengan override). */
    private static final Set<String> RELEVANT_CONFIGS = Set.of("cleanup.policy", "retention.ms", "retention.bytes",
            "min.insync.replicas", "segment.ms", "max.message.bytes", "compression.type", "min.cleanable.dirty.ratio");

    private final Admin admin;
    private final KafkaAdminProperties props;

    public KafkaAdminService(Admin admin, KafkaAdminProperties props) {
        this.admin = admin;
        this.props = props;
    }

    // ------------------------------------------------------------------ tópicos

    public TopicInfoDTO createTopic(TopicRequestDTO request) {
        assertNotReserved(request.name());
        Map<String, String> configs = request.configs() == null ? Map.of() : request.configs();
        NewTopic topic = new NewTopic(request.name(), request.partitions(), (short) request.replicationFactor())
                .configs(configs);
        await(admin.createTopics(List.of(topic)).all());
        log.info("Tópico '{}' creado (particiones={}, réplicas={}, configs={})",
                request.name(), request.partitions(), request.replicationFactor(), configs);
        return getTopic(request.name());
    }

    /** Crea el tópico solo si no existe (usado al arrancar). Devuelve true si lo creó. */
    public boolean createTopicIfMissing(KafkaAdminProperties.TopicDefinition definition) {
        if (listTopics().contains(definition.name())) {
            log.info("Tópico '{}' ya existe, no se modifica", definition.name());
            return false;
        }
        NewTopic topic = new NewTopic(definition.name(), definition.partitions(), (short) definition.replicationFactor())
                .configs(definition.configs());
        await(admin.createTopics(List.of(topic)).all());
        log.info("Tópico '{}' creado al arrancar (particiones={}, réplicas={}, configs={})", definition.name(),
                definition.partitions(), definition.replicationFactor(), definition.configs());
        return true;
    }

    public List<String> listTopics() {
        Set<String> names = await(admin.listTopics().names());
        return new ArrayList<>(new TreeSet<>(names));
    }

    public TopicInfoDTO getTopic(String name) {
        TopicDescription description = await(admin.describeTopics(List.of(name)).allTopicNames()).get(name);
        if (description == null) {
            throw new ResourceNotFoundException("Tópico no encontrado: " + name);
        }
        List<TopicInfoDTO.PartitionInfoDTO> partitions = description.partitions().stream()
                .sorted(Comparator.comparingInt(TopicPartitionInfo::partition))
                .map(p -> new TopicInfoDTO.PartitionInfoDTO(
                        p.partition(),
                        p.leader() == null ? -1 : p.leader().id(),
                        p.replicas().stream().map(Node::id).toList(),
                        p.isr().stream().map(Node::id).toList()))
                .toList();
        int replicationFactor = partitions.isEmpty() ? 0 : partitions.get(0).replicas().size();
        return new TopicInfoDTO(name, partitions.size(), replicationFactor, describeConfigs(name), partitions);
    }

    public TopicInfoDTO updateTopicConfig(String name, Map<String, String> changes) {
        assertNotReserved(name);
        ConfigResource resource = new ConfigResource(ConfigResource.Type.TOPIC, name);
        List<AlterConfigOp> ops = new ArrayList<>();
        changes.forEach((key, value) -> {
            if (key == null || key.isBlank()) {
                throw new InvalidKafkaRequestException("La clave de configuración no puede estar vacía");
            }
            boolean reset = value == null || value.isBlank();
            ops.add(new AlterConfigOp(new ConfigEntry(key, reset ? null : value),
                    reset ? AlterConfigOp.OpType.DELETE : AlterConfigOp.OpType.SET));
        });
        await(admin.incrementalAlterConfigs(Map.of(resource, (Collection<AlterConfigOp>) ops)).all());
        log.info("Configuración del tópico '{}' actualizada: {}", name, changes);
        return getTopic(name);
    }

    public TopicInfoDTO increasePartitions(String name, int totalPartitions) {
        assertNotReserved(name);
        await(admin.createPartitions(Map.of(name, NewPartitions.increaseTo(totalPartitions))).all());
        log.info("Tópico '{}' ampliado a {} particiones", name, totalPartitions);
        return getTopic(name);
    }

    public void deleteTopic(String name) {
        assertNotReserved(name);
        await(admin.deleteTopics(List.of(name)).all());
        log.info("Tópico '{}' eliminado", name);
    }

    private Map<String, String> describeConfigs(String topic) {
        ConfigResource resource = new ConfigResource(ConfigResource.Type.TOPIC, topic);
        Config config = await(admin.describeConfigs(List.of(resource)).all()).get(resource);
        Map<String, String> result = new TreeMap<>();
        if (config != null) {
            for (ConfigEntry entry : config.entries()) {
                boolean overridden = entry.source() == ConfigEntry.ConfigSource.DYNAMIC_TOPIC_CONFIG;
                if (overridden || RELEVANT_CONFIGS.contains(entry.name())) {
                    result.put(entry.name(), entry.value());
                }
            }
        }
        return result;
    }

    // ------------------------------------------------------------------ consumer groups

    public List<ConsumerGroupSummaryDTO> listConsumerGroups() {
        Collection<ConsumerGroupListing> listings = await(admin.listConsumerGroups().all());
        return listings.stream()
                .map(g -> new ConsumerGroupSummaryDTO(g.groupId(), g.state().map(Object::toString).orElse("UNKNOWN")))
                .sorted(Comparator.comparing(ConsumerGroupSummaryDTO::groupId))
                .toList();
    }

    public ConsumerGroupInfoDTO getConsumerGroup(String groupId) {
        ConsumerGroupDescription description =
                await(admin.describeConsumerGroups(List.of(groupId)).all()).get(groupId);
        if (description == null || "DEAD".equals(description.state().name())) {
            throw new ResourceNotFoundException("Consumer group no encontrado: " + groupId);
        }

        List<ConsumerGroupInfoDTO.MemberDTO> members = new ArrayList<>();
        for (MemberDescription m : description.members()) {
            List<String> assigned = m.assignment().topicPartitions().stream()
                    .map(tp -> tp.topic() + "-" + tp.partition()).sorted().toList();
            members.add(new ConsumerGroupInfoDTO.MemberDTO(m.consumerId(), m.clientId(), m.host(), assigned));
        }

        List<ConsumerGroupInfoDTO.PartitionLagDTO> lags = computeLag(groupId);
        long totalLag = lags.stream().mapToLong(ConsumerGroupInfoDTO.PartitionLagDTO::lag).sum();
        return new ConsumerGroupInfoDTO(groupId, description.state().toString(), description.partitionAssignor(),
                members.size(), totalLag, members, lags);
    }

    public void deleteConsumerGroup(String groupId) {
        await(admin.deleteConsumerGroups(List.of(groupId)).all());
        log.info("Consumer group '{}' eliminado", groupId);
    }

    private List<ConsumerGroupInfoDTO.PartitionLagDTO> computeLag(String groupId) {
        Map<TopicPartition, OffsetAndMetadata> committed =
                await(admin.listConsumerGroupOffsets(groupId).partitionsToOffsetAndMetadata());
        if (committed.isEmpty()) {
            return List.of();
        }
        Map<TopicPartition, OffsetSpec> latest = new HashMap<>();
        committed.keySet().forEach(tp -> latest.put(tp, OffsetSpec.latest()));
        Map<TopicPartition, ListOffsetsResult.ListOffsetsResultInfo> ends = await(admin.listOffsets(latest).all());

        List<ConsumerGroupInfoDTO.PartitionLagDTO> result = new ArrayList<>();
        committed.forEach((tp, meta) -> {
            long end = ends.get(tp).offset();
            long done = meta == null ? 0L : meta.offset();
            result.add(new ConsumerGroupInfoDTO.PartitionLagDTO(tp.topic(), tp.partition(), done, end,
                    Math.max(0L, end - done)));
        });
        result.sort(Comparator.comparing(ConsumerGroupInfoDTO.PartitionLagDTO::topic)
                .thenComparingInt(ConsumerGroupInfoDTO.PartitionLagDTO::partition));
        return result;
    }

    // ------------------------------------------------------------------ utilidades

    private void assertNotReserved(String name) {
        for (String prefix : props.reservedPrefixes()) {
            if (name.startsWith(prefix)) {
                throw new InvalidKafkaRequestException(
                        "El nombre '" + name + "' usa el prefijo reservado '" + prefix + "' (tópico interno)");
            }
        }
    }

    /** Espera el resultado de una operación del AdminClient y desenvuelve la excepción real de Kafka. */
    private <T> T await(KafkaFuture<T> future) {
        try {
            return future.get(props.timeoutMs(), TimeUnit.MILLISECONDS);
        } catch (ExecutionException e) {
            Throwable cause = e.getCause();
            if (cause instanceof RuntimeException runtime) {
                throw runtime;
            }
            throw new KafkaUnavailableException("Fallo inesperado de Kafka: " + cause);
        } catch (TimeoutException e) {
            throw new KafkaUnavailableException("Kafka no respondió en " + props.timeoutMs() + " ms");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new KafkaUnavailableException("Operación interrumpida");
        }
    }
}
