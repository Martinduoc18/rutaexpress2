package cl.duoc.rutaexpress.ms_rutaexpress_kafkaadmin.dto;

import java.util.List;
import java.util.Map;

public record TopicInfoDTO(
        String name,
        int partitions,
        int replicationFactor,
        Map<String, String> configs,
        List<PartitionInfoDTO> partitionDetails) {

    public record PartitionInfoDTO(int partition, int leader, List<Integer> replicas, List<Integer> inSyncReplicas) {}
}
