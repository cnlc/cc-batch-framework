package pt.cnlc.app.batch.core;

import java.util.List;

public interface BatchReader<T> {
    List<T> readChunk(long start, long end, int chunkSize);
}

