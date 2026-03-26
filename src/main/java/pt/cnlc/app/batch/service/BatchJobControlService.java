package pt.cnlc.app.batch.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import pt.cnlc.app.batch.model.BatchJobExecution;
import pt.cnlc.app.batch.repository.BatchJobExecutionRepository;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class BatchJobControlService {

    private final BatchJobExecutionRepository jobExecutionRepository;

    public void requestCancel(String jobExecutionId) {
        BatchJobExecution execution = jobExecutionRepository.findById(jobExecutionId)
                .orElseThrow(() -> new IllegalArgumentException("Job execution not found: " + jobExecutionId));
        execution.setCancelRequested(true);
        execution.setCancelRequestedAt(LocalDateTime.now());
        jobExecutionRepository.save(execution);
    }

    public boolean isCancelRequested(String jobExecutionId) {
        return jobExecutionRepository.findById(jobExecutionId)
                .map(BatchJobExecution::isCancelRequested)
                .orElse(false);
    }
}
