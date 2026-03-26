package pt.cnlc.app.batch.policy;

import pt.cnlc.app.batch.runtime.BatchExecutionContext;

public class NeverRetryPolicy implements BatchRetryPolicy {
    @Override
    public boolean canRetry(Throwable throwable, int attempt, BatchExecutionContext context) {
        return false;
    }
}
