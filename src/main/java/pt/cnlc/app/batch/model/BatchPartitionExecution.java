package pt.cnlc.app.batch.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document("batch_partition_executions")
public class BatchPartitionExecution {
    @Id
    private String id;
    private String jobExecutionId;
    private String stepExecutionId;
    private String stepName;
    private int partitionNumber;
    private BatchStatus status;
    private BatchPosition startPosition;
    private BatchPosition endPosition;
    private BatchPosition lastPosition;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private BatchMetrics metrics;
    private String errorMessage;
}
