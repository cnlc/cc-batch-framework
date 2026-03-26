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
@Document("batch_checkpoints")
public class BatchCheckpoint {
    @Id
    private String id;
    private String jobExecutionId;
    private String stepExecutionId;
    private String partitionExecutionId;
    private String stepName;
    private int partitionNumber;
    private BatchPosition position;
    private BatchMetrics metrics;
    private LocalDateTime updatedAt;
}
