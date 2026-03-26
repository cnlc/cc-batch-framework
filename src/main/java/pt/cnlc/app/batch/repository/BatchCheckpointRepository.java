package pt.cnlc.app.batch.repository;

import org.springframework.data.mongodb.repository.MongoRepository;
import pt.cnlc.app.batch.model.BatchCheckpoint;

import java.util.Optional;

public interface BatchCheckpointRepository extends MongoRepository<BatchCheckpoint, String> {
    Optional<BatchCheckpoint> findByPartitionExecutionId(String partitionExecutionId);
}
