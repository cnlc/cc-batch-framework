package pt.cnlc.app.batch.core;

import java.util.List;

public interface BatchWriter<O> {
    void writeChunk(List<O> items);
}

