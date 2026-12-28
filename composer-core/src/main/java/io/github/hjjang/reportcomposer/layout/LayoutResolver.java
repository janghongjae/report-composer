package io.github.hjjang.reportcomposer.layout;

import java.util.ArrayList;
import java.util.LinkedHashSet;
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
        return new ResolvedLayout(tenantId, reorder(distinct(sectionIds), overlay.order()),
                overlay.headings(), overlay.terms());
    }

    /**
     * 같은 식별자가 두 번 들어오면 앞의 것만 남긴다.
     *
     * <p>치환 대상이 이미 공통에 있는 섹션이면 같은 식별자가 둘이 된다.
     * 그대로 두면 같은 섹션이 두 번 렌더되고, HTML 식별자가 겹치며 엑셀은 시트가 둘로 갈린다.
     * 다만 여기서 조용히 합치면 설정이 틀렸다는 사실이 묻히므로,
     * 조립기를 만들 때 미리 끊는다({@code ReportComposer}).
     */
    private List<String> distinct(List<String> sectionIds) {
        return new ArrayList<>(new LinkedHashSet<>(sectionIds));
    }

    private List<String> reorder(List<String> sectionIds, List<String> requested) {
        if (requested.isEmpty()) {
            return sectionIds;
        }
        List<String> reordered = new ArrayList<>();
        for (String sectionId : requested) {
            if (sectionIds.contains(sectionId) && !reordered.contains(sectionId)) {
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
