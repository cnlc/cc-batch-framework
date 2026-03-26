package pt.cnlc.app.batch.lock;

import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Component;
import pt.cnlc.app.batch.config.BatchFrameworkProperties;

import java.time.LocalDateTime;

@Component
@RequiredArgsConstructor
public class MongoBatchJobLockManager implements BatchJobLockManager {

    private final MongoTemplate mongoTemplate;
    private final BatchFrameworkProperties properties;

    @Override
    public boolean acquire(String jobName, String owner) {
        if (!properties.getLock().isEnabled()) {
            return true;
        }

        LocalDateTime now = LocalDateTime.now();
        LocalDateTime expiresAt = now.plusSeconds(properties.getLock().getTtlSeconds());

        Query staleLock = new Query(new Criteria().andOperator(
                Criteria.where("jobName").is(jobName),
                Criteria.where("expiresAt").lt(now)
        ));
        mongoTemplate.remove(staleLock, BatchJobLock.class);

        try {
            mongoTemplate.insert(BatchJobLock.builder()
                    .jobName(jobName)
                    .owner(owner)
                    .acquiredAt(now)
                    .expiresAt(expiresAt)
                    .build());
            return true;
        } catch (DuplicateKeyException ex) {
            return false;
        }
    }

    @Override
    public void release(String jobName, String owner) {
        if (!properties.getLock().isEnabled()) {
            return;
        }
        Query query = new Query(new Criteria().andOperator(
                Criteria.where("jobName").is(jobName),
                Criteria.where("owner").is(owner)
        ));
        mongoTemplate.remove(query, BatchJobLock.class);
    }
}
