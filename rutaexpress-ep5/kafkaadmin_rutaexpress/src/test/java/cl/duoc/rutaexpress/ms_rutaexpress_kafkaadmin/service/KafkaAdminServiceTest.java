package cl.duoc.rutaexpress.ms_rutaexpress_kafkaadmin.service;

import cl.duoc.rutaexpress.ms_rutaexpress_kafkaadmin.config.KafkaAdminProperties;
import cl.duoc.rutaexpress.ms_rutaexpress_kafkaadmin.dto.TopicInfoDTO;
import cl.duoc.rutaexpress.ms_rutaexpress_kafkaadmin.dto.TopicRequestDTO;
import cl.duoc.rutaexpress.ms_rutaexpress_kafkaadmin.exception.InvalidKafkaRequestException;
import cl.duoc.rutaexpress.ms_rutaexpress_kafkaadmin.exception.KafkaUnavailableException;
import org.apache.kafka.clients.admin.Admin;
import org.apache.kafka.clients.admin.AlterConfigOp;
import org.apache.kafka.clients.admin.AlterConfigsResult;
import org.apache.kafka.clients.admin.Config;
import org.apache.kafka.clients.admin.ConfigEntry;
import org.apache.kafka.clients.admin.CreateTopicsResult;
import org.apache.kafka.clients.admin.DeleteTopicsResult;
import org.apache.kafka.clients.admin.DescribeConfigsResult;
import org.apache.kafka.clients.admin.DescribeTopicsResult;
import org.apache.kafka.clients.admin.ListTopicsResult;
import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.clients.admin.TopicDescription;
import org.apache.kafka.common.KafkaFuture;
import org.apache.kafka.common.Node;
import org.apache.kafka.common.TopicPartitionInfo;
import org.apache.kafka.common.config.ConfigResource;
import org.apache.kafka.common.errors.TopicExistsException;
import org.apache.kafka.common.internals.KafkaFutureImpl;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class KafkaAdminServiceTest {

    private final Admin admin = mock(Admin.class);
    private final KafkaAdminProperties props =
            new KafkaAdminProperties(1000, false, List.of("__", "_confluent"), List.of());
    private final KafkaAdminService service = new KafkaAdminService(admin, props);

    private static <T> KafkaFuture<T> failed(Throwable error) {
        KafkaFutureImpl<T> future = new KafkaFutureImpl<>();
        future.completeExceptionally(error);
        return future;
    }

    @Test
    void listaLosTopicosOrdenados() {
        ListTopicsResult result = mock(ListTopicsResult.class);
        when(result.names()).thenReturn(KafkaFuture.completedFuture(Set.of("b.topic", "a.topic")));
        when(admin.listTopics()).thenReturn(result);

        assertEquals(List.of("a.topic", "b.topic"), service.listTopics());
    }

    @Test
    void createTopicIfMissingCreaConParticionesReplicasYConfig() {
        ListTopicsResult listed = mock(ListTopicsResult.class);
        when(listed.names()).thenReturn(KafkaFuture.completedFuture(Set.of()));
        when(admin.listTopics()).thenReturn(listed);
        CreateTopicsResult created = mock(CreateTopicsResult.class);
        when(created.all()).thenReturn(KafkaFuture.completedFuture(null));
        when(admin.createTopics(anyCollection())).thenReturn(created);

        boolean wasCreated = service.createTopicIfMissing(new KafkaAdminProperties.TopicDefinition(
                "rutaexpress.shipments.events", 3, 3, Map.of("retention.ms", "604800000", "cleanup.policy", "delete")));

        assertTrue(wasCreated);
        @SuppressWarnings("unchecked")
        ArgumentCaptor<Collection<NewTopic>> captor = ArgumentCaptor.forClass(Collection.class);
        verify(admin).createTopics(captor.capture());
        NewTopic topic = captor.getValue().iterator().next();
        assertEquals("rutaexpress.shipments.events", topic.name());
        assertEquals(3, topic.numPartitions());
        assertEquals((short) 3, topic.replicationFactor());
        assertEquals("604800000", topic.configs().get("retention.ms"));
        assertEquals("delete", topic.configs().get("cleanup.policy"));
    }

    @Test
    void createTopicIfMissingNoTocaUnTopicoExistente() {
        ListTopicsResult listed = mock(ListTopicsResult.class);
        when(listed.names()).thenReturn(KafkaFuture.completedFuture(Set.of("rutaexpress.shipments.events")));
        when(admin.listTopics()).thenReturn(listed);

        boolean wasCreated = service.createTopicIfMissing(new KafkaAdminProperties.TopicDefinition(
                "rutaexpress.shipments.events", 3, 3, Map.of()));

        assertEquals(false, wasCreated);
        verify(admin, never()).createTopics(anyCollection());
    }

    @Test
    void createTopicPropagaTopicExists() {
        CreateTopicsResult created = mock(CreateTopicsResult.class);
        when(created.all()).thenReturn(failed(new TopicExistsException("ya existe")));
        when(admin.createTopics(anyCollection())).thenReturn(created);

        assertThrows(TopicExistsException.class,
                () -> service.createTopic(new TopicRequestDTO("demo.topic", 1, 1, Map.of())));
    }

    @Test
    void noPermiteTocarTopicosInternos() {
        assertThrows(InvalidKafkaRequestException.class,
                () -> service.createTopic(new TopicRequestDTO("__consumer_offsets", 1, 1, Map.of())));
        assertThrows(InvalidKafkaRequestException.class, () -> service.deleteTopic("__consumer_offsets"));
        assertThrows(InvalidKafkaRequestException.class,
                () -> service.updateTopicConfig("_confluent-metrics", Map.of("retention.ms", "1000")));
        verify(admin, never()).createTopics(anyCollection());
    }

    @Test
    void eliminaUnTopico() {
        DeleteTopicsResult deleted = mock(DeleteTopicsResult.class);
        when(deleted.all()).thenReturn(KafkaFuture.completedFuture(null));
        when(admin.deleteTopics(anyCollection())).thenReturn(deleted);

        service.deleteTopic("demo.topic");

        verify(admin).deleteTopics(List.of("demo.topic"));
    }

    @Test
    void siKafkaNoRespondeSeInformaIndisponible() {
        ListTopicsResult result = mock(ListTopicsResult.class);
        when(result.names()).thenReturn(new KafkaFutureImpl<>());   // nunca se completa -> timeout
        when(admin.listTopics()).thenReturn(result);

        assertThrows(KafkaUnavailableException.class, service::listTopics);
    }

    @Test
    void alterarConfigUsaIncrementalAlterConfigsYDevuelveElTopicoActualizado() {
        AlterConfigsResult altered = mock(AlterConfigsResult.class);
        when(altered.all()).thenReturn(KafkaFuture.completedFuture(null));
        when(admin.incrementalAlterConfigs(any())).thenReturn(altered);

        // describe posterior a la modificación (lo usa getTopic para devolver el estado final)
        Node node = new Node(1, "localhost", 9092);
        TopicDescription description = new TopicDescription("demo.topic", false,
                List.of(new TopicPartitionInfo(0, node, List.of(node), List.of(node))));
        DescribeTopicsResult describedTopics = mock(DescribeTopicsResult.class);
        when(describedTopics.allTopicNames()).thenReturn(KafkaFuture.completedFuture(Map.of("demo.topic", description)));
        when(admin.describeTopics(anyCollection())).thenReturn(describedTopics);
        ConfigResource resource = new ConfigResource(ConfigResource.Type.TOPIC, "demo.topic");
        DescribeConfigsResult describedConfigs = mock(DescribeConfigsResult.class);
        when(describedConfigs.all()).thenReturn(KafkaFuture.completedFuture(
                Map.of(resource, new Config(List.of(new ConfigEntry("retention.ms", "1000"))))));
        when(admin.describeConfigs(anyCollection())).thenReturn(describedConfigs);

        TopicInfoDTO result = service.updateTopicConfig("demo.topic", Map.of("retention.ms", "1000"));

        @SuppressWarnings("unchecked")
        ArgumentCaptor<Map<ConfigResource, Collection<AlterConfigOp>>> captor = ArgumentCaptor.forClass(Map.class);
        verify(admin).incrementalAlterConfigs(captor.capture());
        AlterConfigOp op = captor.getValue().values().iterator().next().iterator().next();
        assertEquals("retention.ms", op.configEntry().name());
        assertEquals("1000", op.configEntry().value());
        assertEquals(AlterConfigOp.OpType.SET, op.opType());
        assertEquals("1000", result.configs().get("retention.ms"));
        assertEquals(1, result.partitions());
        assertEquals(1, result.replicationFactor());
    }
}
