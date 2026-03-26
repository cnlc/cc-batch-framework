package pt.cnlc.app.batch.core;

import pt.cnlc.app.batch.model.BatchPosition;
import pt.cnlc.app.batch.model.ReadResult;
import pt.cnlc.app.batch.runtime.BatchExecutionContext;

public interface BatchReader<I> {
    ReadResult<I> read(BatchPosition position, int chunkSize, BatchExecutionContext context) throws Exception;
}
