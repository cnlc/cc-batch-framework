package pt.cnlc.app.batch.util;

import java.lang.reflect.Method;
import java.util.List;

public class IdExtractor {

    public static <T> long extract(List<T> items) {
        try {
            Method m = items.get(0).getClass().getMethod("getId");
            return (long) m.invoke(items.get(items.size() - 1));
        } catch (Exception e) {
            throw new RuntimeException("Class must have getId() method", e);
        }
    }
}

