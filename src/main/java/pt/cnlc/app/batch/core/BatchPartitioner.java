package pt.cnlc.app.batch.core;

import pt.cnlc.app.batch.model.BatchPartition;

import java.util.List;

public interface BatchPartitioner {
    List<BatchPartition> createPartitions(String jobId, int gridSize);
}

