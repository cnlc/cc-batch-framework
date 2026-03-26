package pt.cnlc.app.batch.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import pt.cnlc.app.batch.model.BatchCheckpoint;
import pt.cnlc.app.batch.model.BatchMetrics;
import pt.cnlc.app.batch.model.BatchPosition;
import pt.cnlc.app.batch.repository.BatchCheckpointRepository;

import java.time.LocalDateTime;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class BatchCheckpointService {

    private final BatchCheckpointRepository checkpointRepository;

    public Optional<BatchCheckpoint> findByPartitionExecutionId(String partitionExecutionId) {
        return checkpointRepository.findByPartitionExecutionId(partitionExecutionId);
    }

    public BatchCheckpoint save(String jobExecutionId,
                                String stepExecutionId,
                                String partitionExecutionId,
                                String stepName,
                                int partitionNumber,
                                BatchPosition position,
                                BatchMetrics metrics) {
        BatchCheckpoint checkpoint = checkpointRepository.findByPartitionExecutionId(partitionExecutionId)
                .orElseGet(BatchCheckpoint::new);

        checkpoint.setJobExecutionId(jobExecutionId);
        checkpoint.setStepExecutionId(stepExecutionId);
        checkpoint.setPartitionExecutionId(partitionExecutionId);
        checkpoint.setStepName(stepName);
        checkpoint.setPartitionNumber(partitionNumber);
        checkpoint.setPosition(position);
        checkpoint.setMetrics(metrics);
        checkpoint.setUpdatedAt(LocalDateTime.now());
        return checkpointRepository.save(checkpoint);
    }
}
