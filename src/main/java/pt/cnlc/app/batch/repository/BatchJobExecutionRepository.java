package pt.cnlc.app.batch.repository;

import org.springframework.data.mongodb.repository.MongoRepository;
import pt.cnlc.app.batch.model.BatchJobExecution;

public interface BatchJobExecutionRepository extends MongoRepository<BatchJobExecution, String> {
}
