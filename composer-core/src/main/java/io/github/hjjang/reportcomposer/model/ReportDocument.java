package io.github.hjjang.reportcomposer.model;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 출력 형식과 무관한 리포트 한 부.
 *
 * <p>웹·인쇄·엑셀이 모두 이 하나를 읽는다. 형식마다 모델을 따로 두면 같은 내용이 세 군데로 갈라져
 * 한쪽만 고쳐지는 일이 생긴다.
 *
 * @param meta 표지에 올리는 항목. 넣은 순서대로 나온다.
 *             조립이 끝난 문서는 읽기만 하는 것이라 바깥에서 고칠 수 없게 둔다
 *
 * @author hjjang
 */
public record ReportDocument(String title, String subtitle, Map<String, String> meta, List<Section> sections) {

    public ReportDocument {
        // 복사만 하고 돌려주면 받은 쪽이 그대로 고칠 수 있다.
        // 렌더러 여럿이 같은 문서를 읽으므로, 하나가 고치면 다른 쪽이 다른 것을 본다.
        meta = Collections.unmodifiableMap(new LinkedHashMap<>(meta));
        sections = List.copyOf(sections);
    }

    /** 해당 식별자의 섹션. 없으면 {@code null}. */
    public Section section(String id) {
        return sections.stream().filter(section -> section.id().equals(id)).findFirst().orElse(null);
    }

    public List<String> sectionIds() {
        return sections.stream().map(Section::id).toList();
    }
}
