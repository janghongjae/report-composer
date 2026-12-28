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

    /** 빠진 섹션 전부. 규칙대로 빠진 것과 터져서 빠진 것이 함께 들어 있다. */
    public List<CompositionNote> omissions() {
        return notes.stream().filter(note -> !note.included()).toList();
    }

    /** 조립 도중 터져서 빠진 섹션. */
    public List<CompositionNote> failures() {
        return notes.stream().filter(CompositionNote::failed).toList();
    }

    /**
     * 터진 섹션 없이 조립됐는지.
     *
     * <p>격리를 켜 두면 섹션이 빠진 문서도 조립에 성공한다.
     * 그대로 내보내도 되는 문서인지는 이 값으로 판단한다.
     */
    public boolean complete() {
        return failures().isEmpty();
    }
}
