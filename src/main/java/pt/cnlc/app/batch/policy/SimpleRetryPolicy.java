package pt.cnlc.app.batch.policy;

import lombok.RequiredArgsConstructor;
import pt.cnlc.app.batch.runtime.BatchExecutionContext;

@RequiredArgsConstructor
public class SimpleRetryPolicy implements BatchRetryPolicy {

    private final int maxAttempts;

    @Override
    public boolean canRetry(Throwable throwable, int attempt, BatchExecutionContext context) {
        return attempt < maxAttempts;
    }
}
