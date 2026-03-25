package pt.cnlc.app.batch.repository;

import org.springframework.data.mongodb.repository.MongoRepository;
import pt.cnlc.app.batch.model.BatchJob;

public interface BatchJobRepository extends MongoRepository<BatchJob, String> {
}

