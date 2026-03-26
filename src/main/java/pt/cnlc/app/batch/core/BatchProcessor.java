package pt.cnlc.app.batch.core;

import pt.cnlc.app.batch.runtime.BatchExecutionContext;

public interface BatchProcessor<I, O> {
    O process(I item, BatchExecutionContext context) throws Exception;
}
