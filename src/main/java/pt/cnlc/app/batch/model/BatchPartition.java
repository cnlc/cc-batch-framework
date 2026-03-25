package pt.cnlc.app.batch.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Document("batch_partitions")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class BatchPartition {

    @Id
    private String id;

    private String jobId;
    private int partitionId;

    private long min;
    private long max;

    private String status; // PENDING, RUNNING, COMPLETED, FAILED

    private Long lastProcessed;
}
