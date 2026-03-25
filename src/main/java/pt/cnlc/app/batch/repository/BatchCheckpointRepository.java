package pt.cnlc.app.batch.repository;

import org.springframework.data.mongodb.repository.MongoRepository;
import pt.cnlc.app.batch.model.BatchCheckpoint;

public interface BatchCheckpointRepository extends MongoRepository<BatchCheckpoint, String> {
}

