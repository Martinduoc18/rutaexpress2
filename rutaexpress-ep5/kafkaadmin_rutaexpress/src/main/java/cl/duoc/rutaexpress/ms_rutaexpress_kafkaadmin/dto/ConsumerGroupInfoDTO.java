package cl.duoc.rutaexpress.ms_rutaexpress_kafkaadmin.dto;

import java.util.List;

public record ConsumerGroupInfoDTO(
        String groupId,
        String state,
        String partitionAssignor,
        int memberCount,
        long totalLag,
        List<MemberDTO> members,
        List<PartitionLagDTO> partitions) {

    public record MemberDTO(String memberId, String clientId, String host, List<String> assignedPartitions) {}

    /** lag = offset final del tópico - offset confirmado por el group. */
    public record PartitionLagDTO(String topic, int partition, long committedOffset, long endOffset, long lag) {}
}
