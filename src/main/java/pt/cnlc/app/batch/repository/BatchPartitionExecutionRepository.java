package pt.cnlc.app.batch.repository;

import org.springframework.data.mongodb.repository.MongoRepository;
import pt.cnlc.app.batch.model.BatchPartitionExecution;
import pt.cnlc.app.batch.model.BatchStatus;

import java.util.List;

public interface BatchPartitionExecutionRepository extends MongoRepository<BatchPartitionExecution, String> {
    List<BatchPartitionExecution> findByStepExecutionId(String stepExecutionId);
    List<BatchPartitionExecution> findByStepExecutionIdAndStatus(String stepExecutionId, BatchStatus status);
}
