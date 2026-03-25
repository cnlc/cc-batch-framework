package pt.cnlc.app.batch.runner;

import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import pt.cnlc.app.batch.model.BatchJob;
import pt.cnlc.app.batch.model.BatchPartition;
import pt.cnlc.app.batch.repository.BatchJobRepository;
import pt.cnlc.app.batch.repository.BatchPartitionRepository;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Future;
import java.util.function.Consumer;

@RequiredArgsConstructor
public class BatchJobRunner {

    private final BatchJobRepository jobRepo;
    private final BatchPartitionRepository partitionRepo;
    private final ThreadPoolTaskExecutor executor;

    public void runJob(BatchJob job, List<BatchPartition> partitions, Consumer<BatchPartition> worker) {

        job.setStatus("RUNNING");
        job.setStartTime(LocalDateTime.now());
        jobRepo.save(job);

        partitionRepo.saveAll(partitions);

        List<Future<?>> futures = new ArrayList<>();

        for (BatchPartition p : partitions) {
            Future<?> future = executor.submit(() -> worker.accept(p));
            futures.add(future);
        }

        for (Future<?> f : futures) {
            try {
                f.get();
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        }

        job.setStatus("COMPLETED");
        job.setEndTime(LocalDateTime.now());
        jobRepo.save(job);
    }
}

