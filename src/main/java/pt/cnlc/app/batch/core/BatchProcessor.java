package pt.cnlc.app.batch.core;

public interface BatchProcessor<I, O> {
    O process(I item);
}

