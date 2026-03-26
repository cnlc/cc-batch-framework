package pt.cnlc.app.batch.lock;

public interface BatchJobLockManager {
    boolean acquire(String jobName, String owner);
    void release(String jobName, String owner);
}
