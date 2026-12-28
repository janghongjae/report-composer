package io.github.hjjang.reportcomposer.demo;

import io.github.hjjang.reportcomposer.entitlement.FeatureMatrix;
import io.github.hjjang.reportcomposer.layout.BaseLayout;
import io.github.hjjang.reportcomposer.layout.LayoutOverlay;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 테넌트별 차이를 모아 둔 곳.
 *
 * <p>실제로는 설정 파일이나 DB에서 읽어 온다. 여기서 중요한 것은
 * **테넌트를 더해도 섹션 구현과 조립 코드가 그대로라는 점**이다.
 *
 * @author hjjang
 */
final class TenantCatalog {

    /** 모든 테넌트가 공유하는 기본 구성. */
    static final BaseLayout BASE = BaseLayout.of(
            "overview", "scores", "itemBreakdown", "trend", "recommendation", "comments", "appendix");

    private TenantCatalog() {
    }

    static Map<String, LayoutOverlay> overlays() {
        Map<String, LayoutOverlay> overlays = new LinkedHashMap<>();

        // 공통 그대로 쓰는 테넌트. 적을 것이 없다.
        overlays.put("tenant-base", LayoutOverlay.none());

        // 표지를 한 장으로 줄이고 자사 용어를 쓰는 테넌트.
        overlays.put("tenant-brief", LayoutOverlay.builder()
                .replace("overview", "briefOverview")
                .remove("appendix")
                .order("scores", "briefOverview")
                .heading("itemBreakdown", "세부 항목 점수")
                .term("응시자", "지원자")
                .build());

        // 검토 의견을 앞으로 올리고 산출 기준 제목만 바꾸는 테넌트.
        overlays.put("tenant-review-first", LayoutOverlay.builder()
                .order("comments", "overview", "scores")
                .heading("appendix", "평가 기준 안내")
                .term("진단", "평가")
                .build());

        return overlays;
    }

    static FeatureMatrix entitlements() {
        return FeatureMatrix.builder()
                // 유료 구성 요소를 산 테넌트만 해당 섹션을 받는다.
                .grant("tenant-base",
                        DiagnosisSections.FEATURE_TREND, DiagnosisSections.FEATURE_RECOMMENDATION)
                .grant("tenant-review-first", DiagnosisSections.FEATURE_TREND)
                // 유료 구성 요소를 사지 않은 테넌트. 등록은 해 둔다.
                // 빼 두면 오타와 구분되지 않아, 섹션이 통째로 빠진 리포트가 조용히 나간다.
                .known("tenant-brief")
                .build();
    }
}
