package pt.cnlc.app.batch.listener;

import pt.cnlc.app.batch.model.BatchJobExecution;

public interface BatchJobListener {
    default void beforeJob(BatchJobExecution execution) {}
    default void afterJob(BatchJobExecution execution) {}
    default void onJobError(BatchJobExecution execution, Throwable throwable) {}
}
