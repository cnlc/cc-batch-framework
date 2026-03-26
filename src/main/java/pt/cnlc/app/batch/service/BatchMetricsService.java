package pt.cnlc.app.batch.service;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import pt.cnlc.app.batch.model.BatchMetrics;
import pt.cnlc.app.batch.model.BatchPartitionExecution;
import pt.cnlc.app.batch.model.BatchStatus;
import pt.cnlc.app.batch.model.BatchStepExecution;
import pt.cnlc.app.batch.repository.BatchPartitionExecutionRepository;
import pt.cnlc.app.batch.repository.BatchStepExecutionRepository;

import java.util.List;

@Service
@RequiredArgsConstructor
public class BatchMetricsService {

    private final BatchPartitionExecutionRepository partitionExecutionRepository;
    private final BatchStepExecutionRepository stepExecutionRepository;
    private final MeterRegistry meterRegistry;

    public void updateStepMetrics(String stepExecutionId) {
        BatchStepExecution stepExecution = stepExecutionRepository.findById(stepExecutionId).orElse(null);
        if (stepExecution == null) {
            return;
        }
        List<BatchPartitionExecution> partitions = partitionExecutionRepository.findByStepExecutionId(stepExecutionId);
        BatchMetrics metrics = new BatchMetrics();
        partitions.forEach(partition -> metrics.merge(partition.getMetrics()));
        stepExecution.setMetrics(metrics);
        stepExecutionRepository.save(stepExecution);
    }

    public void recordPartitionStatus(String jobName, String stepName, BatchStatus status) {
        Counter.builder("batch.partition.status")
                .tag("job", jobName)
                .tag("step", stepName)
                .tag("status", status.name())
                .register(meterRegistry)
                .increment();
    }

    public void recordChunk(String jobName, String stepName, long readCount, long writeCount, long skipCount) {
        Counter.builder("batch.chunk.read")
                .tag("job", jobName)
                .tag("step", stepName)
                .register(meterRegistry)
                .increment(readCount);
        Counter.builder("batch.chunk.write")
                .tag("job", jobName)
                .tag("step", stepName)
                .register(meterRegistry)
                .increment(writeCount);
        Counter.builder("batch.chunk.skip")
                .tag("job", jobName)
                .tag("step", stepName)
                .register(meterRegistry)
                .increment(skipCount);
    }
}
