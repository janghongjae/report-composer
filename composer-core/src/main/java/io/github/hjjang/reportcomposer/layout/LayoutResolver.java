package io.github.hjjang.reportcomposer.layout;

import java.util.ArrayList;
import java.util.List;

/**
 * 공통 구성에 변형을 얹어 최종 구성을 만든다.
 *
 * <p>적용 순서를 고정해 둔다. 순서가 정해져 있지 않으면 같은 설정이 다른 결과를 낳는다.
 * <ol>
 *   <li>치환 — 공통 섹션을 다른 섹션으로 바꾼다</li>
 *   <li>제거 — 치환된 뒤의 식별자를 기준으로 뺀다</li>
 *   <li>추가 — 뒤에 붙인다. 이미 있으면 중복해 넣지 않는다</li>
 *   <li>순서 재지정 — 명시된 것이 앞으로 오고, 나머지는 그때까지의 순서를 지킨다</li>
 * </ol>
 *
 * @author hjjang
 */
public class LayoutResolver {

    public ResolvedLayout resolve(String tenantId, BaseLayout base, LayoutOverlay overlay) {
        List<String> sectionIds = new ArrayList<>(base.sectionIds());
        sectionIds.replaceAll(id -> overlay.replaced().getOrDefault(id, id));
        sectionIds.removeIf(overlay.removed()::contains);
        for (String sectionId : overlay.appended()) {
            if (!sectionIds.contains(sectionId)) {
                sectionIds.add(sectionId);
            }
        }
        return new ResolvedLayout(tenantId, reorder(sectionIds, overlay.order()),
                overlay.headings(), overlay.terms());
    }

    private List<String> reorder(List<String> sectionIds, List<String> requested) {
        if (requested.isEmpty()) {
            return sectionIds;
        }
        List<String> reordered = new ArrayList<>();
        for (String sectionId : requested) {
            if (sectionIds.contains(sectionId)) {
                reordered.add(sectionId);
            }
        }
        for (String sectionId : sectionIds) {
            if (!reordered.contains(sectionId)) {
                reordered.add(sectionId);
            }
        }
        return reordered;
    }
}
