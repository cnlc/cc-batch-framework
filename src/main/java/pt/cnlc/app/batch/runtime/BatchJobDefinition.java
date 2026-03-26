package pt.cnlc.app.batch.runtime;

import lombok.Builder;
import lombok.Singular;
import lombok.Value;

import java.util.List;
import java.util.Map;

@Value
@Builder
public class BatchJobDefinition {
    String name;
    @Singular
    List<BatchStep<?, ?>> steps;
    Map<String, Object> parameters;
}
