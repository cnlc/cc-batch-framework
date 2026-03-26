package pt.cnlc.app.batch.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Collections;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReadResult<I> {
    @Builder.Default
    private List<I> items = Collections.emptyList();

    @Builder.Default
    private BatchPosition nextPosition = BatchPosition.empty();

    private boolean finished;
}
