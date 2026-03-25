package pt.cnlc.app.batch.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;
import java.util.Map;

@Document("batch_jobs")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class BatchJob {

    @Id
    private String id;

    private String name;
    private String status; // RUNNING, COMPLETED, FAILED
    private LocalDateTime startTime;
    private LocalDateTime endTime;

    private int totalPartitions;

    private Map<String, Object> parameters;
}
