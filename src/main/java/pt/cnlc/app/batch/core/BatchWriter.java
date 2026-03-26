package pt.cnlc.app.batch.core;

import pt.cnlc.app.batch.runtime.BatchExecutionContext;

import java.util.List;

public interface BatchWriter<O> {
    void write(List<O> items, BatchExecutionContext context) throws Exception;
}
