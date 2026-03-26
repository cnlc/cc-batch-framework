package pt.cnlc.app.batch.listener;

import pt.cnlc.app.batch.model.BatchPosition;
import pt.cnlc.app.batch.runtime.BatchExecutionContext;

public interface BatchChunkListener {
    default void beforeChunk(BatchExecutionContext context, BatchPosition position) {}
    default void afterChunk(BatchExecutionContext context, BatchPosition position, long readCount, long writeCount) {}
    default void onChunkError(BatchExecutionContext context, BatchPosition position, Throwable throwable) {}
}
