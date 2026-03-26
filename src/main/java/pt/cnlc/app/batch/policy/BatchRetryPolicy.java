package pt.cnlc.app.batch.policy;

import pt.cnlc.app.batch.runtime.BatchExecutionContext;

public interface BatchRetryPolicy {
    boolean canRetry(Throwable throwable, int attempt, BatchExecutionContext context);
}
