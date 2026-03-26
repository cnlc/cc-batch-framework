package pt.cnlc.app.batch.repository;

import org.springframework.data.mongodb.repository.MongoRepository;
import pt.cnlc.app.batch.model.BatchDeadLetter;

public interface BatchDeadLetterRepository extends MongoRepository<BatchDeadLetter, String> {
}
