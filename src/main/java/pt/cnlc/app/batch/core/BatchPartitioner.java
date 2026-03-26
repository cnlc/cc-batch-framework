package pt.cnlc.app.batch.core;

import pt.cnlc.app.batch.model.BatchPartitionPlan;
import pt.cnlc.app.batch.runtime.BatchExecutionContext;

import java.util.List;

public interface BatchPartitioner {
    List<BatchPartitionPlan> partition(BatchExecutionContext context) throws Exception;
}
