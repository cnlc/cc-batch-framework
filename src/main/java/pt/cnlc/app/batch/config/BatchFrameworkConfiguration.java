package pt.cnlc.app.batch.config;

import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.data.mongodb.repository.config.EnableMongoRepositories;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import pt.cnlc.app.batch.listener.BatchChunkListener;
import pt.cnlc.app.batch.listener.BatchJobListener;
import pt.cnlc.app.batch.listener.BatchStepListener;
import pt.cnlc.app.batch.listener.NoOpBatchChunkListener;
import pt.cnlc.app.batch.listener.NoOpBatchJobListener;
import pt.cnlc.app.batch.listener.NoOpBatchStepListener;
import pt.cnlc.app.batch.lock.BatchJobLockManager;
import pt.cnlc.app.batch.lock.MongoBatchJobLockManager;

@AutoConfiguration
@ComponentScan(basePackages = "pt.cnlc.app.batch")
@EnableMongoRepositories(basePackages = "pt.cnlc.app.batch.repository")
@EnableConfigurationProperties(BatchFrameworkProperties.class)
public class BatchFrameworkConfiguration {

    @Bean(name = "batchTaskExecutor")
    @ConditionalOnMissingBean(name = "batchTaskExecutor")
    public ThreadPoolTaskExecutor batchTaskExecutor(BatchFrameworkProperties properties) {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(properties.getExecutor().getCorePoolSize());
        executor.setMaxPoolSize(properties.getExecutor().getMaxPoolSize());
        executor.setQueueCapacity(properties.getExecutor().getQueueCapacity());
        executor.setThreadNamePrefix(properties.getExecutor().getThreadNamePrefix());
        executor.setWaitForTasksToCompleteOnShutdown(properties.getExecutor().isWaitForTasksToCompleteOnShutdown());
        executor.setAwaitTerminationSeconds(properties.getExecutor().getAwaitTerminationSeconds());
        executor.initialize();
        return executor;
    }

    @Bean
    @ConditionalOnMissingBean
    public MeterRegistry meterRegistry() {
        return new SimpleMeterRegistry();
    }

    @Bean
    @ConditionalOnMissingBean
    public BatchJobListener batchJobListener() {
        return new NoOpBatchJobListener();
    }

    @Bean
    @ConditionalOnMissingBean
    public BatchStepListener batchStepListener() {
        return new NoOpBatchStepListener();
    }

    @Bean
    @ConditionalOnMissingBean
    public BatchChunkListener batchChunkListener() {
        return new NoOpBatchChunkListener();
    }

    @Bean
    @ConditionalOnMissingBean
    public BatchJobLockManager batchJobLockManager(MongoBatchJobLockManager manager) {
        return manager;
    }
}
