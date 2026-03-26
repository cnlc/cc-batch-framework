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
@Document("batch_step_executions")
public class BatchStepExecution {
    @Id
    private String id;
    private String jobExecutionId;
    private String stepName;
    private BatchStatus status;
    private int chunkSize;
    private int gridSize;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private BatchMetrics metrics;
    private String errorMessage;
}
