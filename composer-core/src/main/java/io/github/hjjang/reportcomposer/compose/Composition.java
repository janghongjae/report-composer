package io.github.hjjang.reportcomposer.compose;

import io.github.hjjang.reportcomposer.layout.ResolvedLayout;
import io.github.hjjang.reportcomposer.model.ReportDocument;

import java.util.List;

/**
 * 조립 결과와 그 과정의 기록.
 *
 * <p>문서만 들고 있으면 "이 리포트가 어떤 설정으로 나갔나"에 답할 수 없다.
 * 설정은 그 사이에 바뀌었을 수 있어, 나중에 다시 조립해 보는 것으로는 재현이 되지 않는다.
 * 그래서 확정된 구성을 결과에 함께 남긴다. 잘못 나간 리포트를 되짚는 출발점이다.
 *
 * @param layout 이 문서를 만들어 낸 확정 구성. 섹션 차례·제목·용어가 들어 있다
 *
 * @author hjjang
 */
public record Composition(String tenantId, ResolvedLayout layout,
                          ReportDocument document, List<CompositionNote> notes) {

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
