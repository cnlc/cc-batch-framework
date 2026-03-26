package pt.cnlc.app.batch.runtime;

import lombok.Builder;
import lombok.Value;

import java.util.Collections;
import java.util.Map;

@Value
@Builder(toBuilder = true)
public class BatchExecutionContext {
    String jobExecutionId;
    String stepExecutionId;
    String partitionExecutionId;
    String jobName;
    String stepName;
    Integer partitionNumber;
    Map<String, Object> parameters;

    public Map<String, Object> safeParameters() {
        return parameters == null ? Collections.emptyMap() : Collections.unmodifiableMap(parameters);
    }
}
