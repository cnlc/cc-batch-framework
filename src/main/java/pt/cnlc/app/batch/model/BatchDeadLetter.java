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
@Document("batch_dead_letters")
public class BatchDeadLetter {
    @Id
    private String id;
    private String jobExecutionId;
    private String stepExecutionId;
    private String partitionExecutionId;
    private String stepName;
    private Integer partitionNumber;
    private String stage;
    private String itemPayload;
    private String errorMessage;
    private String errorType;
    private LocalDateTime createdAt;
}
