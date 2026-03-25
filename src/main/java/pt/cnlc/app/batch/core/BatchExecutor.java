package pt.cnlc.app.batch.core;

import lombok.RequiredArgsConstructor;
import pt.cnlc.app.batch.model.BatchCheckpoint;
import pt.cnlc.app.batch.model.BatchPartition;
import pt.cnlc.app.batch.repository.BatchCheckpointRepository;
import pt.cnlc.app.batch.repository.BatchPartitionRepository;
import pt.cnlc.app.batch.util.IdExtractor;

import java.util.List;

@RequiredArgsConstructor
public class BatchExecutor<I, O> {

    private final BatchReader<I> reader;
    private final BatchProcessor<I, O> processor;
    private final BatchWriter<O> writer;

    private final BatchCheckpointRepository checkpointRepo;
    private final BatchPartitionRepository partitionRepo;

    public void executePartition(BatchPartition partition, int chunkSize) {

        partition.setStatus("RUNNING");
        partitionRepo.save(partition);

        long start = partition.getLastProcessed() != null
                ? partition.getLastProcessed() + 1
                : partition.getMin();

        long end = partition.getMax();

        while (start <= end) {

            List<I> chunk = reader.readChunk(start, end, chunkSize);

            if (chunk.isEmpty()) break;

            List<O> processed = chunk.stream()
                    .map(processor::process)
                    .toList();

            writer.writeChunk(processed);

            long lastId = IdExtractor.extract(chunk);

            checkpointRepo.save(new BatchCheckpoint(
                    partition.getJobId() + "-" + partition.getPartitionId(),
                    partition.getJobId(),
                    partition.getPartitionId(),
                    lastId
            ));

            partition.setLastProcessed(lastId);
            partitionRepo.save(partition);

            start = lastId + 1;
        }

        partition.setStatus("COMPLETED");
        partitionRepo.save(partition);
    }
}

