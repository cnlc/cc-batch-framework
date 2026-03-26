package pt.cnlc.app.batch.policy;

import pt.cnlc.app.batch.runtime.BatchExecutionContext;

public interface BatchSkipPolicy {
    boolean shouldSkip(Throwable throwable, Object item, long currentSkipCount, BatchExecutionContext context);
}
