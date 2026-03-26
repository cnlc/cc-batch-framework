package pt.cnlc.app.batch.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document("batch_job_executions")
public class BatchJobExecution {
    @Id
    private String id;
    private String jobName;
    private BatchStatus status;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private Map<String, Object> parameters;
    private List<String> stepNames;
    private String errorMessage;
    private boolean cancelRequested;
    private LocalDateTime cancelRequestedAt;
}
