package pt.cnlc.app.batch.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Service;
import pt.cnlc.app.batch.config.BatchFrameworkProperties;
import pt.cnlc.app.batch.listener.BatchJobListener;
import pt.cnlc.app.batch.listener.BatchStepListener;
import pt.cnlc.app.batch.lock.BatchJobLockManager;
import pt.cnlc.app.batch.model.BatchJobExecution;
import pt.cnlc.app.batch.model.BatchMetrics;
import pt.cnlc.app.batch.model.BatchPartitionExecution;
import pt.cnlc.app.batch.model.BatchPartitionPlan;
import pt.cnlc.app.batch.model.BatchStatus;
import pt.cnlc.app.batch.model.BatchStepExecution;
import pt.cnlc.app.batch.repository.BatchJobExecutionRepository;
import pt.cnlc.app.batch.repository.BatchPartitionExecutionRepository;
import pt.cnlc.app.batch.repository.BatchStepExecutionRepository;
import pt.cnlc.app.batch.runtime.BatchExecutionContext;
import pt.cnlc.app.batch.runtime.BatchJobDefinition;
import pt.cnlc.app.batch.runtime.BatchStep;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class BatchJobLauncher {

    private final BatchJobExecutionRepository jobExecutionRepository;
    private final BatchStepExecutionRepository stepExecutionRepository;
    private final BatchPartitionExecutionRepository partitionExecutionRepository;
    private final BatchPartitionWorker partitionWorker;
    private final ThreadPoolTaskExecutor batchTaskExecutor;
    private final BatchJobLockManager lockManager;
    private final BatchJobListener batchJobListener;
    private final BatchStepListener defaultStepListener;
    private final BatchFrameworkProperties properties;

    public BatchJobExecution run(BatchJobDefinition jobDefinition) {
        return runInternal(jobDefinition, null);
    }

    public BatchJobExecution rerunFailedPartitions(String previousJobExecutionId, BatchJobDefinition jobDefinition) {
        return runInternal(jobDefinition, previousJobExecutionId);
    }

    private BatchJobExecution runInternal(BatchJobDefinition jobDefinition, String previousJobExecutionId) {
        String lockOwner = properties.getLock().getOwner();
        if (!lockManager.acquire(jobDefinition.getName(), lockOwner)) {
            throw new IllegalStateException("Job lock already acquired for job: " + jobDefinition.getName());
        }

        BatchJobExecution jobExecution = BatchJobExecution.builder()
                .jobName(jobDefinition.getName())
                .status(BatchStatus.RUNNING)
                .startTime(LocalDateTime.now())
                .parameters(jobDefinition.getParameters())
                .stepNames(jobDefinition.getSteps().stream().map(BatchStep::getName).toList())
                .build();

        jobExecution = jobExecutionRepository.save(jobExecution);
        batchJobListener.beforeJob(jobExecution);

        log.info("Job started. jobExecutionId={}, jobName={}, steps={}, replaySource={}",
                jobExecution.getId(), jobDefinition.getName(), jobExecution.getStepNames(), previousJobExecutionId);

        try {
            for (BatchStep<?, ?> step : jobDefinition.getSteps()) {
                runStep(jobExecution, step, jobDefinition.getParameters(), previousJobExecutionId);
                if (jobExecutionRepository.findById(jobExecution.getId()).map(BatchJobExecution::isCancelRequested).orElse(false)) {
                    throw new IllegalStateException("Job canceled by request. jobExecutionId=" + jobExecution.getId());
                }
            }

            jobExecution.setStatus(BatchStatus.COMPLETED);
            jobExecution.setEndTime(LocalDateTime.now());
            jobExecutionRepository.save(jobExecution);
            batchJobListener.afterJob(jobExecution);

            log.info("Job completed. jobExecutionId={}, jobName={}", jobExecution.getId(), jobDefinition.getName());
            return jobExecution;
        } catch (Exception e) {
            jobExecution.setStatus(jobExecution.isCancelRequested() ? BatchStatus.CANCELED : BatchStatus.FAILED);
            jobExecution.setEndTime(LocalDateTime.now());
            jobExecution.setErrorMessage(e.getMessage());
            jobExecutionRepository.save(jobExecution);
            batchJobListener.onJobError(jobExecution, e);

            log.error("Job failed. jobExecutionId={}, jobName={}, reason={}",
                    jobExecution.getId(), jobDefinition.getName(), e.getMessage(), e);
            throw new RuntimeException("Job failed: " + jobDefinition.getName(), e);
        } finally {
            lockManager.release(jobDefinition.getName(), lockOwner);
        }
    }

    @SuppressWarnings("unchecked")
    private <I, O> void runStep(BatchJobExecution jobExecution,
                                BatchStep<?, ?> rawStep,
                                Map<String, Object> parameters,
                                String previousJobExecutionId) throws Exception {

        BatchStep<I, O> step = (BatchStep<I, O>) rawStep;

        BatchStepExecution stepExecution = BatchStepExecution.builder()
                .jobExecutionId(jobExecution.getId())
                .stepName(step.getName())
                .status(BatchStatus.RUNNING)
                .chunkSize(step.getChunkSize())
                .gridSize(step.getGridSize())
                .startTime(LocalDateTime.now())
                .metrics(new BatchMetrics())
                .build();

        stepExecution = stepExecutionRepository.save(stepExecution);
        defaultStepListener.beforeStep(stepExecution);
        for (BatchStepListener listener : step.getStepListeners()) {
            listener.beforeStep(stepExecution);
        }

        BatchExecutionContext rootContext = BatchExecutionContext.builder()
                .jobExecutionId(jobExecution.getId())
                .stepExecutionId(stepExecution.getId())
                .jobName(jobExecution.getJobName())
                .stepName(step.getName())
                .parameters(parameters)
                .build();

        log.info("Step started. jobExecutionId={}, stepExecutionId={}, stepName={}, chunkSize={}, gridSize={}",
                jobExecution.getId(), stepExecution.getId(), step.getName(), step.getChunkSize(), step.getGridSize());

        List<BatchPartitionExecution> partitionExecutions = previousJobExecutionId == null
                ? createPartitionExecutions(jobExecution, stepExecution, step, step.getPartitioner().partition(rootContext))
                : createFailedPartitionReplays(previousJobExecutionId, step, jobExecution, stepExecution);

        if (partitionExecutions.isEmpty()) {
            stepExecution.setStatus(BatchStatus.COMPLETED);
            stepExecution.setEndTime(LocalDateTime.now());
            stepExecutionRepository.save(stepExecution);
            defaultStepListener.afterStep(stepExecution);
            for (BatchStepListener listener : step.getStepListeners()) {
                listener.afterStep(stepExecution);
            }
            log.info("Step skipped because there are no partitions to execute. stepExecutionId={}, stepName={}", stepExecution.getId(), step.getName());
            return;
        }

        try {
            executePartitions(step, rootContext, partitionExecutions);
            aggregateStepMetrics(stepExecution, partitionExecutions);
            boolean anyCanceled = partitionExecutionRepository.findByStepExecutionId(stepExecution.getId()).stream()
                    .anyMatch(p -> p.getStatus() == BatchStatus.CANCELED);
            boolean anyFailed = partitionExecutionRepository.findByStepExecutionId(stepExecution.getId()).stream()
                    .anyMatch(p -> p.getStatus() == BatchStatus.FAILED);
            stepExecution.setStatus(anyCanceled ? BatchStatus.CANCELED : (anyFailed ? BatchStatus.FAILED : BatchStatus.COMPLETED));
            stepExecution.setEndTime(LocalDateTime.now());
            stepExecutionRepository.save(stepExecution);

            if (stepExecution.getStatus() == BatchStatus.COMPLETED) {
                defaultStepListener.afterStep(stepExecution);
                for (BatchStepListener listener : step.getStepListeners()) {
                    listener.afterStep(stepExecution);
                }
                log.info("Step completed. jobExecutionId={}, stepExecutionId={}, stepName={}, metrics={}",
                        jobExecution.getId(), stepExecution.getId(), step.getName(), stepExecution.getMetrics());
            } else {
                throw new IllegalStateException("Step did not complete successfully. status=" + stepExecution.getStatus());
            }
        } catch (Exception e) {
            aggregateStepMetrics(stepExecution, partitionExecutions);
            stepExecution.setStatus(jobExecutionRepository.findById(jobExecution.getId()).map(BatchJobExecution::isCancelRequested).orElse(false)
                    ? BatchStatus.CANCELED : BatchStatus.FAILED);
            stepExecution.setEndTime(LocalDateTime.now());
            stepExecution.setErrorMessage(e.getMessage());
            stepExecutionRepository.save(stepExecution);
            defaultStepListener.onStepError(stepExecution, e);
            for (BatchStepListener listener : step.getStepListeners()) {
                listener.onStepError(stepExecution, e);
            }

            log.error("Step failed. jobExecutionId={}, stepExecutionId={}, stepName={}, reason={}",
                    jobExecution.getId(), stepExecution.getId(), step.getName(), e.getMessage(), e);
            throw e;
        }
    }

    private <I, O> void executePartitions(BatchStep<I, O> step,
                                          BatchExecutionContext rootContext,
                                          List<BatchPartitionExecution> partitionExecutions) throws Exception {

        List<Future<?>> futures = new ArrayList<>();

        for (BatchPartitionExecution partitionExecution : partitionExecutions) {
            BatchExecutionContext partitionContext = rootContext.toBuilder()
                    .partitionExecutionId(partitionExecution.getId())
                    .partitionNumber(partitionExecution.getPartitionNumber())
                    .build();

            futures.add(batchTaskExecutor.submit(() -> partitionWorker.executePartition(partitionExecution, step, partitionContext)));
        }

        try {
            for (Future<?> future : futures) {
                future.get();
            }
        } catch (ExecutionException | InterruptedException e) {
            if (step.isFailFast()) {
                for (Future<?> future : futures) {
                    future.cancel(true);
                }
            }
            if (e instanceof InterruptedException interruptedException) {
                Thread.currentThread().interrupt();
                throw interruptedException;
            }
            throw e;
        }
    }

    private <I, O> List<BatchPartitionExecution> createPartitionExecutions(BatchJobExecution jobExecution,
                                                                           BatchStepExecution stepExecution,
                                                                           BatchStep<I, O> step,
                                                                           List<BatchPartitionPlan> partitionPlans) {
        List<BatchPartitionExecution> executions = partitionPlans.stream()
                .map(plan -> BatchPartitionExecution.builder()
                        .jobExecutionId(jobExecution.getId())
                        .stepExecutionId(stepExecution.getId())
                        .stepName(step.getName())
                        .partitionNumber(plan.getPartitionNumber())
                        .status(BatchStatus.PENDING)
                        .startPosition(plan.getStartPosition())
                        .endPosition(plan.getEndPosition())
                        .lastPosition(plan.getStartPosition())
                        .metrics(new BatchMetrics())
                        .build())
                .toList();
        return partitionExecutionRepository.saveAll(executions);
    }

    private <I, O> List<BatchPartitionExecution> createFailedPartitionReplays(String previousJobExecutionId,
                                                                              BatchStep<I, O> step,
                                                                              BatchJobExecution newJobExecution,
                                                                              BatchStepExecution newStepExecution) {
        return stepExecutionRepository.findByJobExecutionIdAndStepName(previousJobExecutionId, step.getName())
                .map(previousStep -> partitionExecutionRepository.findByStepExecutionIdAndStatus(previousStep.getId(), BatchStatus.FAILED)
                        .stream()
                        .map(previousPartition -> BatchPartitionExecution.builder()
                                .jobExecutionId(newJobExecution.getId())
                                .stepExecutionId(newStepExecution.getId())
                                .stepName(step.getName())
                                .partitionNumber(previousPartition.getPartitionNumber())
                                .status(BatchStatus.PENDING)
                                .startPosition(previousPartition.getLastPosition() == null ? previousPartition.getStartPosition() : previousPartition.getLastPosition())
                                .endPosition(previousPartition.getEndPosition())
                                .lastPosition(previousPartition.getLastPosition())
                                .metrics(new BatchMetrics())
                                .build())
                        .collect(Collectors.collectingAndThen(Collectors.toList(), partitionExecutionRepository::saveAll)))
                .orElseGet(List::of);
    }

    private void aggregateStepMetrics(BatchStepExecution stepExecution,
                                      List<BatchPartitionExecution> partitionExecutions) {
        List<BatchPartitionExecution> freshPartitions = partitionExecutionRepository.findByStepExecutionId(stepExecution.getId());
        BatchMetrics metrics = new BatchMetrics();
        freshPartitions.forEach(partition -> metrics.merge(partition.getMetrics()));
        stepExecution.setMetrics(metrics);
    }
}
