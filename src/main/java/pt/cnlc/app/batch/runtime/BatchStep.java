package pt.cnlc.app.batch.runtime;

import lombok.Builder;
import lombok.Singular;
import lombok.Value;
import pt.cnlc.app.batch.core.BatchPartitioner;
import pt.cnlc.app.batch.core.BatchProcessor;
import pt.cnlc.app.batch.core.BatchReader;
import pt.cnlc.app.batch.core.BatchWriter;
import pt.cnlc.app.batch.listener.BatchChunkListener;
import pt.cnlc.app.batch.listener.BatchStepListener;
import pt.cnlc.app.batch.policy.BatchRetryPolicy;
import pt.cnlc.app.batch.policy.BatchSkipPolicy;

import java.time.Duration;
import java.util.List;

@Value
@Builder
public class BatchStep<I, O> {
    String name;
    int chunkSize;
    int gridSize;
    BatchPartitioner partitioner;
    BatchReader<I> reader;
    BatchProcessor<I, O> processor;
    BatchWriter<O> writer;
    BatchRetryPolicy retryPolicy;
    BatchSkipPolicy skipPolicy;
    @Builder.Default
    boolean failFast = true;
    Duration partitionTimeout;
    Integer retrySafetyCap;
    @Singular("listener")
    List<BatchStepListener> stepListeners;
    @Singular("chunkListener")
    List<BatchChunkListener> chunkListeners;
}
