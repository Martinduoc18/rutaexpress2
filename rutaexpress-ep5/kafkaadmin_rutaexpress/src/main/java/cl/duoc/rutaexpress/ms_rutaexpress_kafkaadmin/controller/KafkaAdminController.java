package cl.duoc.rutaexpress.ms_rutaexpress_kafkaadmin.controller;

import cl.duoc.rutaexpress.ms_rutaexpress_kafkaadmin.dto.ConsumerGroupInfoDTO;
import cl.duoc.rutaexpress.ms_rutaexpress_kafkaadmin.dto.ConsumerGroupSummaryDTO;
import cl.duoc.rutaexpress.ms_rutaexpress_kafkaadmin.dto.PartitionsUpdateDTO;
import cl.duoc.rutaexpress.ms_rutaexpress_kafkaadmin.dto.TopicConfigUpdateDTO;
import cl.duoc.rutaexpress.ms_rutaexpress_kafkaadmin.dto.TopicInfoDTO;
import cl.duoc.rutaexpress.ms_rutaexpress_kafkaadmin.dto.TopicRequestDTO;
import cl.duoc.rutaexpress.ms_rutaexpress_kafkaadmin.service.KafkaAdminService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * API REST de administración de Kafka (todas requieren JWT del IDaaS).
 *
 *   POST   /api/v1/kafka/topics                       -> crear tópico (particiones, réplicas, configs)
 *   GET    /api/v1/kafka/topics                       -> listar tópicos
 *   GET    /api/v1/kafka/topics/{name}                -> describir (particiones, líderes, ISR, configs)
 *   PUT    /api/v1/kafka/topics/{name}/config         -> modificar configuración (retención, cleanup.policy...)
 *   PUT    /api/v1/kafka/topics/{name}/partitions     -> ampliar particiones
 *   DELETE /api/v1/kafka/topics/{name}                -> eliminar tópico
 *   GET    /api/v1/kafka/consumer-groups              -> listar consumer groups
 *   GET    /api/v1/kafka/consumer-groups/{id}         -> describir group (miembros, asignación, lag)
 *   DELETE /api/v1/kafka/consumer-groups/{id}         -> eliminar group (debe estar sin miembros)
 */
@RestController
@RequestMapping("/api/v1/kafka")
public class KafkaAdminController {

    private final KafkaAdminService service;

    public KafkaAdminController(KafkaAdminService service) {
        this.service = service;
    }

    @PostMapping("/topics")
    public ResponseEntity<TopicInfoDTO> createTopic(@Valid @RequestBody TopicRequestDTO request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.createTopic(request));
    }

    @GetMapping("/topics")
    public ResponseEntity<List<String>> listTopics() {
        return ResponseEntity.ok(service.listTopics());
    }

    @GetMapping("/topics/{name}")
    public ResponseEntity<TopicInfoDTO> getTopic(@PathVariable String name) {
        return ResponseEntity.ok(service.getTopic(name));
    }

    @PutMapping("/topics/{name}/config")
    public ResponseEntity<TopicInfoDTO> updateConfig(@PathVariable String name,
                                                     @Valid @RequestBody TopicConfigUpdateDTO request) {
        return ResponseEntity.ok(service.updateTopicConfig(name, request.configs()));
    }

    @PutMapping("/topics/{name}/partitions")
    public ResponseEntity<TopicInfoDTO> increasePartitions(@PathVariable String name,
                                                           @Valid @RequestBody PartitionsUpdateDTO request) {
        return ResponseEntity.ok(service.increasePartitions(name, request.totalPartitions()));
    }

    @DeleteMapping("/topics/{name}")
    public ResponseEntity<Void> deleteTopic(@PathVariable String name) {
        service.deleteTopic(name);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/consumer-groups")
    public ResponseEntity<List<ConsumerGroupSummaryDTO>> listGroups() {
        return ResponseEntity.ok(service.listConsumerGroups());
    }

    @GetMapping("/consumer-groups/{groupId}")
    public ResponseEntity<ConsumerGroupInfoDTO> getGroup(@PathVariable String groupId) {
        return ResponseEntity.ok(service.getConsumerGroup(groupId));
    }

    @DeleteMapping("/consumer-groups/{groupId}")
    public ResponseEntity<Void> deleteGroup(@PathVariable String groupId) {
        service.deleteConsumerGroup(groupId);
        return ResponseEntity.noContent().build();
    }
}
