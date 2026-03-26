package pt.cnlc.app.batch.listener;

import pt.cnlc.app.batch.model.BatchStepExecution;

public interface BatchStepListener {
    default void beforeStep(BatchStepExecution execution) {}
    default void afterStep(BatchStepExecution execution) {}
    default void onStepError(BatchStepExecution execution, Throwable throwable) {}
}
