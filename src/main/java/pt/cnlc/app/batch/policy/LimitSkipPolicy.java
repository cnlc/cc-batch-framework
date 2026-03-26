package pt.cnlc.app.batch.policy;

import lombok.RequiredArgsConstructor;
import pt.cnlc.app.batch.runtime.BatchExecutionContext;

@RequiredArgsConstructor
public class LimitSkipPolicy implements BatchSkipPolicy {

    private final long maxSkips;

    @Override
    public boolean shouldSkip(Throwable throwable, Object item, long currentSkipCount, BatchExecutionContext context) {
        return currentSkipCount < maxSkips;
    }
}
