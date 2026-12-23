package io.github.hjjang.reportcomposer.layout;

import java.util.List;
import java.util.Map;

/**
 * 공통과 변형을 합쳐 확정된 구성.
 *
 * @author hjjang
 */
public record ResolvedLayout(
        String tenantId,
        List<String> sectionIds,
        Map<String, String> headings,
        Map<String, String> terms) {

    public ResolvedLayout {
        sectionIds = List.copyOf(sectionIds);
        headings = Map.copyOf(headings);
        terms = Map.copyOf(terms);
    }
}
