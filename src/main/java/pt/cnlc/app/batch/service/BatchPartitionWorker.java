package pt.cnlc.app.batch.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import pt.cnlc.app.batch.config.BatchFrameworkProperties;
import pt.cnlc.app.batch.listener.BatchChunkListener;
import pt.cnlc.app.batch.model.BatchCheckpoint;
import pt.cnlc.app.batch.model.BatchMetrics;
import pt.cnlc.app.batch.model.BatchPartitionExecution;
import pt.cnlc.app.batch.model.BatchPosition;
import pt.cnlc.app.batch.model.BatchStatus;
import pt.cnlc.app.batch.model.ReadResult;
import pt.cnlc.app.batch.policy.BatchRetryPolicy;
import pt.cnlc.app.batch.policy.BatchSkipPolicy;
import pt.cnlc.app.batch.policy.FailFastSkipPolicy;
import pt.cnlc.app.batch.policy.NeverRetryPolicy;
import pt.cnlc.app.batch.repository.BatchPartitionExecutionRepository;
import pt.cnlc.app.batch.runtime.BatchExecutionContext;
import pt.cnlc.app.batch.runtime.BatchStep;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.TimeoutException;

@Slf4j
@Service
@RequiredArgsConstructor
public class BatchPartitionWorker {

    private final BatchCheckpointService checkpointService;
    private final BatchPartitionExecutionRepository partitionExecutionRepository;
    private final BatchJobControlService jobControlService;
    private final BatchDeadLetterService deadLetterService;
    private final BatchMetricsService metricsService;
    private final BatchFrameworkProperties properties;

    public <I, O> void executePartition(BatchPartitionExecution partitionExecution,
                                        BatchStep<I, O> step,
                                        BatchExecutionContext context) {

        BatchRetryPolicy retryPolicy = step.getRetryPolicy() == null ? new NeverRetryPolicy() : step.getRetryPolicy();
        BatchSkipPolicy skipPolicy = step.getSkipPolicy() == null ? new FailFastSkipPolicy() : step.getSkipPolicy();
        int retrySafetyCap = step.getRetrySafetyCap() == null ? properties.getRetry().getSafetyMaxAttempts() : step.getRetrySafetyCap();

        partitionExecution.setStatus(BatchStatus.RUNNING);
        partitionExecution.setStartTime(LocalDateTime.now());
        partitionExecution.setMetrics(Optional.ofNullable(partitionExecution.getMetrics()).orElseGet(BatchMetrics::new));
        partitionExecutionRepository.save(partitionExecution);
        metricsService.recordPartitionStatus(context.getJobName(), context.getStepName(), BatchStatus.RUNNING);

        BatchPosition currentPosition = resolveStartPosition(partitionExecution);
        LocalDateTime partitionStartedAt = LocalDateTime.now();

        log.info("Starting partition. step={}, partition={}, startPosition={}, endPosition={}",
                context.getStepName(), context.getPartitionNumber(), currentPosition, partitionExecution.getEndPosition());

        try {
            while (true) {
                checkCanceled(context);
                checkTimeout(step.getPartitionTimeout(), partitionStartedAt, context);

                for (BatchChunkListener chunkListener : step.getChunkListeners()) {
                    chunkListener.beforeChunk(context, currentPosition);
                }

                ReadResult<I> readResult;
                try {
                    readResult = step.getReader().read(currentPosition, step.getChunkSize(), context);
                } catch (Exception e) {
                    notifyChunkError(step, context, currentPosition, e);
                    throw e;
                }

                List<I> items = readResult.getItems() == null ? List.of() : readResult.getItems();

                if (items.isEmpty() && readResult.isFinished()) {
                    log.info("Partition finished with no more data. step={}, partition={}",
                            context.getStepName(), context.getPartitionNumber());
                    break;
                }

                partitionExecution.getMetrics().incrementRead(items.size());
                List<O> processedItems = new ArrayList<>(items.size());

                for (I item : items) {
                    checkCanceled(context);
                    try {
                        O processed = processWithRetry(step, retryPolicy, item, context, retrySafetyCap);
                        if (processed != null) {
                            processedItems.add(processed);
                            partitionExecution.getMetrics().incrementProcessed(1);
                        }
                    } catch (Exception e) {
                        boolean skip = skipPolicy.shouldSkip(e, item, partitionExecution.getMetrics().getSkipCount(), context);
                        if (skip) {
                            partitionExecution.getMetrics().incrementSkip(1);
                            deadLetterService.save(context, "PROCESS", item, e);
                            log.warn("Skipping item after processing failure. step={}, partition={}, item={}, reason={}",
                                    context.getStepName(), context.getPartitionNumber(), item, e.getMessage(), e);
                            continue;
                        }
                        notifyChunkError(step, context, currentPosition, e);
                        throw e;
                    }
                }

                if (!processedItems.isEmpty()) {
                    try {
                        writeWithRetry(step, retryPolicy, processedItems, context, retrySafetyCap);
                        partitionExecution.getMetrics().incrementWrite(processedItems.size());
                    } catch (Exception e) {
                        deadLetterService.save(context, "WRITE", processedItems, e);
                        notifyChunkError(step, context, currentPosition, e);
                        throw e;
                    }
                }

                currentPosition = readResult.getNextPosition() == null ? currentPosition : readResult.getNextPosition();
                partitionExecution.setLastPosition(currentPosition);
                partitionExecutionRepository.save(partitionExecution);
                checkpointService.save(
                        context.getJobExecutionId(),
                        context.getStepExecutionId(),
                        context.getPartitionExecutionId(),
                        context.getStepName(),
                        context.getPartitionNumber(),
                        currentPosition,
                        partitionExecution.getMetrics()
                );
                metricsService.updateStepMetrics(context.getStepExecutionId());
                metricsService.recordChunk(context.getJobName(), context.getStepName(), items.size(), processedItems.size(), partitionExecution.getMetrics().getSkipCount());

                for (BatchChunkListener chunkListener : step.getChunkListeners()) {
                    chunkListener.afterChunk(context, currentPosition, items.size(), processedItems.size());
                }

                log.info("Chunk committed. step={}, partition={}, read={}, processed={}, written={}, skipped={}, nextPosition={}, finished={}",
                        context.getStepName(), context.getPartitionNumber(), items.size(), processedItems.size(), processedItems.size(),
                        partitionExecution.getMetrics().getSkipCount(), currentPosition, readResult.isFinished());

                if (readResult.isFinished()) {
                    break;
                }
            }

            partitionExecution.setStatus(BatchStatus.COMPLETED);
            partitionExecution.setEndTime(LocalDateTime.now());
            partitionExecutionRepository.save(partitionExecution);
            metricsService.updateStepMetrics(context.getStepExecutionId());
            metricsService.recordPartitionStatus(context.getJobName(), context.getStepName(), BatchStatus.COMPLETED);

            log.info("Partition completed. step={}, partition={}, metrics={}",
                    context.getStepName(), context.getPartitionNumber(), partitionExecution.getMetrics());

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            markCanceled(partitionExecution, context, "Interrupted");
            throw new RuntimeException("Partition execution interrupted for step=%s, partition=%s"
                    .formatted(context.getStepName(), context.getPartitionNumber()), e);
        } catch (Exception e) {
            if (e instanceof JobCanceledException) {
                markCanceled(partitionExecution, context, e.getMessage());
                throw new RuntimeException(e.getMessage(), e);
            }
            partitionExecution.setStatus(BatchStatus.FAILED);
            partitionExecution.setEndTime(LocalDateTime.now());
            partitionExecution.setErrorMessage(e.getMessage());
            partitionExecution.getMetrics().incrementError(1);
            partitionExecutionRepository.save(partitionExecution);
            metricsService.updateStepMetrics(context.getStepExecutionId());
            metricsService.recordPartitionStatus(context.getJobName(), context.getStepName(), BatchStatus.FAILED);

            log.error("Partition failed. step={}, partition={}, position={}, reason={}",
                    context.getStepName(), context.getPartitionNumber(), currentPosition, e.getMessage(), e);

            throw new RuntimeException("Partition execution failed for step=%s, partition=%s"
                    .formatted(context.getStepName(), context.getPartitionNumber()), e);
        }
    }

    private void markCanceled(BatchPartitionExecution partitionExecution, BatchExecutionContext context, String reason) {
        partitionExecution.setStatus(BatchStatus.CANCELED);
        partitionExecution.setEndTime(LocalDateTime.now());
        partitionExecution.setErrorMessage(reason);
        partitionExecutionRepository.save(partitionExecution);
        metricsService.updateStepMetrics(context.getStepExecutionId());
        metricsService.recordPartitionStatus(context.getJobName(), context.getStepName(), BatchStatus.CANCELED);
        log.warn("Partition canceled. step={}, partition={}, reason={}", context.getStepName(), context.getPartitionNumber(), reason);
    }

    private BatchPosition resolveStartPosition(BatchPartitionExecution partitionExecution) {
        Optional<BatchCheckpoint> checkpoint = checkpointService.findByPartitionExecutionId(partitionExecution.getId());
        return checkpoint.map(BatchCheckpoint::getPosition).orElse(partitionExecution.getStartPosition());
    }

    private void checkCanceled(BatchExecutionContext context) throws JobCanceledException, InterruptedException {
        if (Thread.currentThread().isInterrupted()) {
            throw new InterruptedException("Partition thread interrupted");
        }
        if (jobControlService.isCancelRequested(context.getJobExecutionId())) {
            throw new JobCanceledException("Cancellation requested for jobExecutionId=" + context.getJobExecutionId());
        }
    }

    private void checkTimeout(Duration timeout, LocalDateTime startedAt, BatchExecutionContext context) throws TimeoutException {
        if (timeout == null) {
            return;
        }
        if (Duration.between(startedAt, LocalDateTime.now()).compareTo(timeout) > 0) {
            throw new TimeoutException("Partition timeout exceeded for step=%s, partition=%s".formatted(context.getStepName(), context.getPartitionNumber()));
        }
    }

    private <I, O> O processWithRetry(BatchStep<I, O> step,
                                      BatchRetryPolicy retryPolicy,
                                      I item,
                                      BatchExecutionContext context,
                                      int retrySafetyCap) throws Exception {
        int attempt = 1;
        while (true) {
            if (attempt > retrySafetyCap) {
                throw new IllegalStateException("Retry safety cap exceeded during processor execution. cap=" + retrySafetyCap);
            }
            try {
                return step.getProcessor().process(item, context);
            } catch (Exception e) {
                if (!retryPolicy.canRetry(e, attempt, context)) {
                    throw e;
                }
                log.warn("Retrying processor. step={}, partition={}, attempt={}, item={}, reason={}",
                        context.getStepName(), context.getPartitionNumber(), attempt, item, e.getMessage(), e);
                attempt++;
            }
        }
    }

    private <I, O> void writeWithRetry(BatchStep<I, O> step,
                                       BatchRetryPolicy retryPolicy,
                                       List<O> items,
                                       BatchExecutionContext context,
                                       int retrySafetyCap) throws Exception {
        int attempt = 1;
        while (true) {
            if (attempt > retrySafetyCap) {
                throw new IllegalStateException("Retry safety cap exceeded during writer execution. cap=" + retrySafetyCap);
            }
            try {
                step.getWriter().write(items, context);
                return;
            } catch (Exception e) {
                if (!retryPolicy.canRetry(e, attempt, context)) {
                    throw e;
                }
                log.warn("Retrying writer. step={}, partition={}, attempt={}, size={}, reason={}",
                        context.getStepName(), context.getPartitionNumber(), attempt, items.size(), e.getMessage(), e);
                attempt++;
            }
        }
    }

    private <I, O> void notifyChunkError(BatchStep<I, O> step,
                                         BatchExecutionContext context,
                                         BatchPosition position,
                                         Throwable throwable) {
        for (BatchChunkListener chunkListener : step.getChunkListeners()) {
            chunkListener.onChunkError(context, position, throwable);
        }
    }

    private static class JobCanceledException extends Exception {
        public JobCanceledException(String message) {
            super(message);
        }
    }
}
