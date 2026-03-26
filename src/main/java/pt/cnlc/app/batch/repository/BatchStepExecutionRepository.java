package pt.cnlc.app.batch.repository;

import org.springframework.data.mongodb.repository.MongoRepository;
import pt.cnlc.app.batch.model.BatchStepExecution;

import java.util.List;
import java.util.Optional;

public interface BatchStepExecutionRepository extends MongoRepository<BatchStepExecution, String> {
    List<BatchStepExecution> findByJobExecutionId(String jobExecutionId);
    Optional<BatchStepExecution> findByJobExecutionIdAndStepName(String jobExecutionId, String stepName);
}
