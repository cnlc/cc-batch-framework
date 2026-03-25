package pt.cnlc.app.batch.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Document("batch_checkpoints")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class BatchCheckpoint {

    @Id
    private String id;

    private String jobId;
    private int partitionId;

    private Long lastProcessed;
}
