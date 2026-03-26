package pt.cnlc.app.batch.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BatchPartitionPlan {
    private int partitionNumber;
    private BatchPosition startPosition;
    private BatchPosition endPosition;
}
