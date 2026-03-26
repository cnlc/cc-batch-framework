# CC Batch Framework

## Overview
CC Batch Framework is a production-grade, cursor-based batch processing framework built on top of Spring and MongoDB. It is designed for high scalability, fault tolerance, and operational observability.

## Key Capabilities
- Partitioned parallel processing
- Cursor-based navigation (no reliance on numeric IDs)
- Restartability with partition-level checkpoints
- Retry and skip policies
- Dead-letter handling
- Distributed job locking (MongoDB)
- Fail-fast or fail-safe execution modes
- Cooperative job cancellation
- Partition-level timeouts
- Micrometer metrics integration
- Lifecycle listeners (step/chunk hooks)

## Architecture

### Core Concepts
- Job: Orchestrates multiple steps
- Step: Logical processing unit
- Partition: Parallel execution slice
- Checkpoint: Persisted state for restart
- Position: Cursor state (flexible Map-based)

### Execution Flow
1. Job is launched
2. Steps are executed sequentially
3. Each step is partitioned
4. Partitions run in parallel
5. Each partition:
   - Reads data via cursor
   - Processes items
   - Writes results
   - Saves checkpoint
6. Metrics are aggregated
7. Job completes or fails

## Configuration

```yaml
app:
  batch:
    executor:
      core-pool-size: 4
      max-pool-size: 4
      queue-capacity: 100
      thread-name-prefix: batch-worker-
    lock:
      enabled: true
      owner: node-a
      ttl-seconds: 3600
    retry:
      safety-max-attempts: 1000
    dead-letter:
      enabled: true
```

## Example Usage

```java
BatchStep<Collaborateur, EmployeeMg> step = BatchStep.<Collaborateur, EmployeeMg>builder()
        .name("collaborateur-import")
        .chunkSize(500)
        .gridSize(4)
        .partitioner(collaborateurPartitioner)
        .reader(collaborateurReader)
        .processor(collaborateurProcessor)
        .writer(collaborateurWriter)
        .retryPolicy(new SimpleRetryPolicy(3))
        .skipPolicy(new LimitSkipPolicy(50))
        .failFast(true)
        .partitionTimeout(Duration.ofMinutes(10))
        .build();
```

## Operational Features
- Full structured logging
- Metrics per job/step/partition
- Dead-letter storage for failed records
- Resume failed executions safely

## Future Enhancements
- Distributed scheduling
- UI dashboard for monitoring
- Advanced retry strategies
- Data lineage tracking

## Conclusion
CC Batch Framework provides a robust foundation for enterprise batch processing workloads, enabling scalable, observable, and fault-tolerant data pipelines.
