package pt.cnlc.app.batch.policy;

import pt.cnlc.app.batch.runtime.BatchExecutionContext;

public class FailFastSkipPolicy implements BatchSkipPolicy {
    @Override
    public boolean shouldSkip(Throwable throwable, Object item, long currentSkipCount, BatchExecutionContext context) {
        return false;
    }
}
