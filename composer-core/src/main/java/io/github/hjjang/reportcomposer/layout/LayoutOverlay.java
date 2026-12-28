package io.github.hjjang.reportcomposer.layout;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Collections;
import java.util.Map;
import java.util.Set;

/**
 * 공통 구성 위에 얹는 테넌트별 변형.
 *
 * <p>테넌트마다 구성을 통째로 적어 두면, 공통이 바뀔 때 모든 테넌트를 손봐야 한다.
 * 차이만 적어 두면 공통 변경이 전부에 자동으로 반영되고, 테넌트 파일에는 "무엇이 다른지"만 남는다.
 *
 * @param removed  공통에서 빼는 섹션
 * @param replaced 공통 섹션을 다른 섹션으로 바꿈 (원래 식별자 → 새 식별자)
 * @param appended 뒤에 더하는 섹션
 * @param order    순서 재지정. 여기 적힌 것이 앞으로 오고 나머지는 기존 순서를 지킨다
 * @param headings 섹션 제목 치환
 * @param terms    본문 용어 치환
 *
 * @author hjjang
 */
public record LayoutOverlay(
        Set<String> removed,
        Map<String, String> replaced,
        List<String> appended,
        List<String> order,
        Map<String, String> headings,
        Map<String, String> terms) {

    public LayoutOverlay {
        removed = Set.copyOf(removed);
        replaced = ordered(replaced);
        appended = List.copyOf(appended);
        order = List.copyOf(order);
        headings = ordered(headings);
        terms = ordered(terms);
    }

    /** 공통을 그대로 쓰는 테넌트. */
    public static LayoutOverlay none() {
        return builder().build();
    }

    public static Builder builder() {
        return new Builder();
    }

    /** 이 변형이 참조하는 모든 섹션 식별자. 등록 여부를 미리 확인하는 데 쓴다. */
    public Set<String> referencedSections() {
        Set<String> referenced = new LinkedHashSet<>();
        referenced.addAll(removed);
        referenced.addAll(replaced.keySet());
        referenced.addAll(replaced.values());
        referenced.addAll(appended);
        referenced.addAll(order);
        referenced.addAll(headings.keySet());
        return referenced;
    }

    /**
     * @author hjjang
     */
    public static final class Builder {

        private final Set<String> removed = new LinkedHashSet<>();
        private final Map<String, String> replaced = new LinkedHashMap<>();
        private final List<String> appended = new ArrayList<>();
        private final List<String> order = new ArrayList<>();
        private final Map<String, String> headings = new LinkedHashMap<>();
        private final Map<String, String> terms = new LinkedHashMap<>();

        public Builder remove(String... sectionIds) {
            removed.addAll(List.of(sectionIds));
            return this;
        }

        public Builder replace(String original, String replacement) {
            replaced.put(original, replacement);
            return this;
        }

        public Builder append(String... sectionIds) {
            appended.addAll(List.of(sectionIds));
            return this;
        }

        public Builder order(String... sectionIds) {
            order.addAll(List.of(sectionIds));
            return this;
        }

        public Builder heading(String sectionId, String heading) {
            headings.put(sectionId, heading);
            return this;
        }

        public Builder term(String original, String replacement) {
            terms.put(original, replacement);
            return this;
        }

        public LayoutOverlay build() {
            return new LayoutOverlay(removed, replaced, appended, order, headings, terms);
        }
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
