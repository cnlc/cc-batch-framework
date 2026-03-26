package pt.cnlc.app.batch.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import pt.cnlc.app.batch.config.BatchFrameworkProperties;
import pt.cnlc.app.batch.model.BatchDeadLetter;
import pt.cnlc.app.batch.repository.BatchDeadLetterRepository;
import pt.cnlc.app.batch.runtime.BatchExecutionContext;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class BatchDeadLetterService {

    private final BatchDeadLetterRepository repository;
    private final BatchFrameworkProperties properties;

    public void save(BatchExecutionContext context, String stage, Object item, Throwable throwable) {
        if (!properties.getDeadLetter().isEnabled()) {
            return;
        }
        repository.save(BatchDeadLetter.builder()
                .jobExecutionId(context.getJobExecutionId())
                .stepExecutionId(context.getStepExecutionId())
                .partitionExecutionId(context.getPartitionExecutionId())
                .stepName(context.getStepName())
                .partitionNumber(context.getPartitionNumber())
                .stage(stage)
                .itemPayload(item == null ? null : String.valueOf(item))
                .errorMessage(throwable == null ? null : throwable.getMessage())
                .errorType(throwable == null ? null : throwable.getClass().getName())
                .createdAt(LocalDateTime.now())
                .build());
    }
}
