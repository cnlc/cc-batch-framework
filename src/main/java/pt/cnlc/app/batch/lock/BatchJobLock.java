package pt.cnlc.app.batch.lock;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document("batch_job_locks")
public class BatchJobLock {
    @Id
    private String id;

    @Indexed(unique = true)
    private String jobName;
    private String owner;
    private LocalDateTime acquiredAt;
    private LocalDateTime expiresAt;
}
