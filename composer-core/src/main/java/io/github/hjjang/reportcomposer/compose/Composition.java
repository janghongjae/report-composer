package io.github.hjjang.reportcomposer.compose;

import io.github.hjjang.reportcomposer.model.ReportDocument;

import java.util.List;

/**
 * 조립 결과와 그 과정의 기록.
 *
 * @author hjjang
 */
public record Composition(String tenantId, ReportDocument document, List<CompositionNote> notes) {

    public Composition {
        notes = List.copyOf(notes);
    }

    public List<CompositionNote> omissions() {
        return notes.stream().filter(note -> !note.included()).toList();
    }
}
