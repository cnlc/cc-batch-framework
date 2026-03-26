package pt.cnlc.app.batch.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BatchPosition {

    @Builder.Default
    private Map<String, Object> state = new HashMap<>();

    public static BatchPosition empty() {
        return BatchPosition.builder().state(new HashMap<>()).build();
    }

    public static BatchPosition of(String key, Object value) {
        Map<String, Object> state = new HashMap<>();
        state.put(key, value);
        return BatchPosition.builder().state(state).build();
    }

    public Map<String, Object> asMap() {
        return Collections.unmodifiableMap(state);
    }

    public Object get(String key) {
        return state.get(key);
    }

    public <T> T get(String key, Class<T> type) {
        Object value = state.get(key);
        if (value == null) return null;
        if (type.isInstance(value)) return type.cast(value);
        if (type == String.class) return type.cast(String.valueOf(value));
        if (type == Long.class) return type.cast(getLong(key));
        if (type == Integer.class) return type.cast(getInteger(key));
        if (type == Boolean.class) return type.cast(Boolean.valueOf(String.valueOf(value)));
        throw new IllegalArgumentException("Unsupported conversion for key '%s' to type %s".formatted(key, type.getName()));
    }

    public String getString(String key) {
        return get(key, String.class);
    }

    public Long getLong(String key) {
        Object value = state.get(key);
        if (value == null) return null;
        if (value instanceof Number number) return number.longValue();
        return Long.parseLong(String.valueOf(value));
    }

    public Integer getInteger(String key) {
        Object value = state.get(key);
        if (value == null) return null;
        if (value instanceof Number number) return number.intValue();
        return Integer.parseInt(String.valueOf(value));
    }
}
