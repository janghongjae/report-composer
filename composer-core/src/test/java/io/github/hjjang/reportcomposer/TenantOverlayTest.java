package io.github.hjjang.reportcomposer;

import io.github.hjjang.reportcomposer.compose.Composition;
import io.github.hjjang.reportcomposer.compose.DocumentHeader;
import io.github.hjjang.reportcomposer.compose.ReportComposer;
import io.github.hjjang.reportcomposer.entitlement.Entitlements;
import io.github.hjjang.reportcomposer.entitlement.FeatureMatrix;
import io.github.hjjang.reportcomposer.layout.BaseLayout;
import io.github.hjjang.reportcomposer.layout.LayoutOverlay;
import io.github.hjjang.reportcomposer.model.MetricSection;
import io.github.hjjang.reportcomposer.model.TableSection;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * 테넌트 변형이 공통 구성 위에서 제대로 접히는지.
 *
 * @author hjjang
 */
class TenantOverlayTest {

    private static final BaseLayout BASE =
            BaseLayout.of("summary", "metrics", "items", "detail", "comments", "appendix");

    private ReportComposer<SampleReport.Source> composerWith(Map<String, LayoutOverlay> overlays,
                                                             Entitlements entitlements) {
        return new ReportComposer<>(SampleReport.registry(), BASE, overlays, entitlements);
    }

    private Composition compose(ReportComposer<SampleReport.Source> composer, String tenantId) {
        return composer.compose(SampleReport.Source.full(), tenantId,
                DocumentHeader.of("진단 결과", "2026년"));
    }

    @Test
    @DisplayName("변형을 두지 않은 테넌트는 공통 구성을 그대로 받는다")
    void tenantWithoutOverlayGetsTheBaseLayout() {
        ReportComposer<SampleReport.Source> composer =
                composerWith(Map.of(), Entitlements.unrestricted());

        Composition composition = compose(composer, "tenant-default");

        assertThat(composition.document().sectionIds())
                .containsExactly("summary", "metrics", "items", "detail", "comments", "appendix");
    }

    @Test
    @DisplayName("신규 테넌트는 변형 설정만 더하면 된다 — 섹션과 조립 코드는 그대로다")
    void newTenantNeedsConfigurationOnly() {
        Map<String, LayoutOverlay> overlays = new LinkedHashMap<>();
        overlays.put("tenant-a", LayoutOverlay.none());
        ReportComposer<SampleReport.Source> before =
                composerWith(overlays, Entitlements.unrestricted());

        // 같은 레지스트리·같은 공통 구성에 변형 한 줄만 더한다.
        overlays.put("tenant-b", LayoutOverlay.builder()
                .remove("appendix")
                .replace("summary", "altSummary")
                .append("comments")
                .order("metrics", "altSummary")
                .heading("items", "세부 항목")
                .term("응시자", "지원자")
                .build());
        ReportComposer<SampleReport.Source> after =
                composerWith(overlays, Entitlements.unrestricted());

        assertThat(compose(before, "tenant-a").document().sectionIds())
                .isEqualTo(compose(after, "tenant-a").document().sectionIds());

        assertThat(compose(after, "tenant-b").document().sectionIds())
                .containsExactly("metrics", "altSummary", "items", "detail", "comments");
    }

    @Test
    @DisplayName("치환·제거·추가·순서가 정해진 차례로 적용된다")
    void overlayStepsApplyInOrder() {
        LayoutOverlay overlay = LayoutOverlay.builder()
                .replace("summary", "altSummary")
                .remove("detail", "appendix")
                .append("comments")
                .order("items")
                .build();
        ReportComposer<SampleReport.Source> composer =
                composerWith(Map.of("t", overlay), Entitlements.unrestricted());

        assertThat(compose(composer, "t").document().sectionIds())
                .containsExactly("items", "altSummary", "metrics", "comments");
    }

    @Test
    @DisplayName("이미 들어 있는 섹션을 다시 추가해도 중복되지 않는다")
    void appendingAnExistingSectionIsIgnored() {
        ReportComposer<SampleReport.Source> composer = composerWith(
                Map.of("t", LayoutOverlay.builder().append("metrics").build()),
                Entitlements.unrestricted());

        assertThat(compose(composer, "t").document().sectionIds())
                .containsExactlyElementsOf(BASE.sectionIds());
    }

    @Test
    @DisplayName("제목 치환과 용어 치환이 본문·표 열·수치 라벨에 모두 걸린다")
    void wordingOverridesReachEveryTextSlot() {
        ReportComposer<SampleReport.Source> composer = composerWith(
                Map.of("t", LayoutOverlay.builder()
                        .heading("items", "세부 항목")
                        .term("응시자", "지원자")
                        .build()),
                Entitlements.unrestricted());

        var document = compose(composer, "t").document();
        TableSection items = (TableSection) document.section("items");
        MetricSection metrics = (MetricSection) document.section("metrics");

        assertThat(items.heading()).isEqualTo("세부 항목");
        assertThat(items.columns()).containsExactly("항목", "지원자 점수");
        assertThat(metrics.metrics().get(0).label()).isEqualTo("지원자 점수");
        assertThat(((io.github.hjjang.reportcomposer.model.NarrativeSection)
                document.section("summary")).paragraphs().get(0)).contains("지원자");
    }

    @Test
    @DisplayName("용어 치환은 수치의 부가설명까지 닿고 값은 건드리지 않는다")
    void wordingOverridesReachMetricNotesButNotValues() {
        ReportComposer<SampleReport.Source> composer = composerWith(
                Map.of("t", LayoutOverlay.builder().term("상위", "상위권").build()),
                Entitlements.unrestricted());

        MetricSection metrics = (MetricSection) compose(composer, "t").document().section("metrics");

        assertThat(metrics.metrics().get(1).note()).isEqualTo("상위권 30%");
        assertThat(metrics.metrics().get(1).value()).isEqualTo("B");
    }

    @Test
    @DisplayName("표의 행은 데이터이므로 용어 치환 대상이 아니다")
    void tableRowsAreLeftAlone() {
        ReportComposer<SampleReport.Source> composer = composerWith(
                Map.of("t", LayoutOverlay.builder().term("항목", "영역").build()),
                Entitlements.unrestricted());

        TableSection items = (TableSection) compose(composer, "t").document().section("items");

        assertThat(items.columns()).containsExactly("영역", "응시자 점수");
        assertThat(items.rows().get(0).get(0)).isEqualTo("항목 1");
    }

    @Test
    @DisplayName("등록되지 않은 섹션을 가리키면 리포트를 만들기 전에 막는다")
    void unknownSectionFailsAtWiringTime() {
        assertThatThrownBy(() -> composerWith(
                Map.of("t", LayoutOverlay.builder().append("nope").build()),
                Entitlements.unrestricted()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("nope");
    }

    @Test
    @DisplayName("허용되지 않은 기능의 섹션은 빠지고 사유가 남는다")
    void sectionsBeyondEntitlementAreOmitted() {
        FeatureMatrix matrix = FeatureMatrix.builder()
                .grant("paid", SampleReport.PREMIUM_DETAIL)
                .known("free")
                .build();
        ReportComposer<SampleReport.Source> composer = composerWith(Map.of(), matrix);

        assertThat(compose(composer, "paid").document().sectionIds()).contains("detail");

        Composition free = compose(composer, "free");
        assertThat(free.document().sectionIds()).doesNotContain("detail");
        assertThat(free.omissions())
                .singleElement()
                .satisfies(note -> {
                    assertThat(note.sectionId()).isEqualTo("detail");
                    assertThat(note.reason()).contains(SampleReport.PREMIUM_DETAIL);
                });
    }

    @Test
    @DisplayName("담을 내용이 없는 섹션은 빈 채로 나가지 않는다")
    void emptySectionsAreDropped() {
        ReportComposer<SampleReport.Source> composer =
                composerWith(Map.of(), Entitlements.unrestricted());

        Composition composition = composer.compose(SampleReport.Source.withoutComments(), "t",
                DocumentHeader.of("진단 결과", "2026년"));

        assertThat(composition.document().sectionIds()).doesNotContain("comments");
        assertThat(composition.omissions())
                .anySatisfy(note -> {
                    assertThat(note.sectionId()).isEqualTo("comments");
                    assertThat(note.reason()).isEqualTo("담을 내용이 없음");
                });
    }
}
