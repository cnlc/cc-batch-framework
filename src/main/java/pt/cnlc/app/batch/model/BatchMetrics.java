package pt.cnlc.app.batch.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BatchMetrics {
    @Builder.Default
    private long readCount = 0;
    @Builder.Default
    private long processedCount = 0;
    @Builder.Default
    private long writeCount = 0;
    @Builder.Default
    private long skipCount = 0;
    @Builder.Default
    private long errorCount = 0;

    public void incrementRead(long delta) { this.readCount += delta; }
    public void incrementProcessed(long delta) { this.processedCount += delta; }
    public void incrementWrite(long delta) { this.writeCount += delta; }
    public void incrementSkip(long delta) { this.skipCount += delta; }
    public void incrementError(long delta) { this.errorCount += delta; }

    public void merge(BatchMetrics other) {
        if (other == null) return;
        incrementRead(other.readCount);
        incrementProcessed(other.processedCount);
        incrementWrite(other.writeCount);
        incrementSkip(other.skipCount);
        incrementError(other.errorCount);
    }
}
