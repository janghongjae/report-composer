package io.github.hjjang.reportcomposer.layout;

import java.util.List;
import java.util.Collections;
import java.util.LinkedHashMap;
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
        headings = ordered(headings);
        terms = ordered(terms);
    }

    /**
     * 선언한 순서를 지키는 불변 맵.
     *
     * <p>{@code Map.copyOf}는 순회 순서를 보장하지 않고 실행마다 달라진다.
     * 용어 치환은 앞 규칙의 결과에 뒤 규칙이 다시 걸릴 수 있어 순서가 결과를 바꾸므로,
     * 그대로 쓰면 같은 설정이 실행마다 다른 리포트를 낸다.
     */
    private static Map<String, String> ordered(Map<String, String> source) {
        return Collections.unmodifiableMap(new LinkedHashMap<>(source));
    }
}
