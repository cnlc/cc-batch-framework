package pt.cnlc.app.batch.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Getter
@Setter
@ConfigurationProperties(prefix = "app.batch")
public class BatchFrameworkProperties {

    private Executor executor = new Executor();
    private Lock lock = new Lock();
    private Retry retry = new Retry();
    private DeadLetter deadLetter = new DeadLetter();

    @Getter
    @Setter
    public static class Executor {
        private int corePoolSize = 4;
        private int maxPoolSize = 4;
        private int queueCapacity = 100;
        private String threadNamePrefix = "batch-worker-";
        private boolean waitForTasksToCompleteOnShutdown = true;
        private int awaitTerminationSeconds = 60;
    }

    @Getter
    @Setter
    public static class Lock {
        private boolean enabled = true;
        private String owner = "default-node";
        private long ttlSeconds = 3600;
    }

    @Getter
    @Setter
    public static class Retry {
        private int safetyMaxAttempts = 1000;
    }

    @Getter
    @Setter
    public static class DeadLetter {
        private boolean enabled = true;
    }
}
