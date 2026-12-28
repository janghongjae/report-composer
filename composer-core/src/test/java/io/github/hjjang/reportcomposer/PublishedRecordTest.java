package io.github.hjjang.reportcomposer;

import io.github.hjjang.reportcomposer.compose.Composition;
import io.github.hjjang.reportcomposer.compose.DocumentHeader;
import io.github.hjjang.reportcomposer.compose.ReportComposer;
import io.github.hjjang.reportcomposer.entitlement.Entitlements;
import io.github.hjjang.reportcomposer.layout.BaseLayout;
import io.github.hjjang.reportcomposer.layout.LayoutOverlay;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * 나간 리포트를 나중에 되짚을 수 있는지, 그리고 조립이 끝난 문서가 변하지 않는지.
 *
 * @author hjjang
 */
class PublishedRecordTest {

    private static final BaseLayout BASE =
            BaseLayout.of("summary", "metrics", "items", "appendix");

    private Composition composeTenantA() {
        LayoutOverlay overlay = LayoutOverlay.builder()
                .order("items", "summary")
                .heading("metrics", "지표 요약")
                .term("응시자", "지원자")
                .build();
        ReportComposer<SampleReport.Source> composer = new ReportComposer<>(
                SampleReport.registry(), BASE, Map.of("tenant-a", overlay),
                Entitlements.unrestricted());

        Map<String, String> meta = new LinkedHashMap<>();
        meta.put("대상", "김응시자");
        return composer.compose(SampleReport.Source.full(), "tenant-a",
                new DocumentHeader("리포트", "2026년", meta));
    }

    @Test
    @DisplayName("결과에 확정 구성이 함께 남는다 — 설정이 바뀐 뒤에도 되짚을 수 있게")
    void compositionKeepsTheLayoutThatProducedIt() {
        Composition composition = composeTenantA();

        assertThat(composition.layout().tenantId()).isEqualTo("tenant-a");
        assertThat(composition.layout().sectionIds())
                .containsExactly("items", "summary", "metrics", "appendix");
        assertThat(composition.layout().headings()).containsEntry("metrics", "지표 요약");
        assertThat(composition.layout().terms()).containsEntry("응시자", "지원자");
    }

    @Test
    @DisplayName("남은 구성은 실제로 나간 문서와 맞는다")
    void keptLayoutMatchesTheDocumentThatWentOut() {
        Composition composition = composeTenantA();

        // 권한이나 내용 때문에 빠진 섹션을 빼면, 문서의 차례는 확정 구성의 차례를 따른다.
        assertThat(composition.document().sectionIds())
                .containsExactlyElementsOf(composition.layout().sectionIds().stream()
                        .filter(id -> composition.document().section(id) != null)
                        .toList());
    }

    @Test
    @DisplayName("조립이 끝난 문서의 표지는 바깥에서 고칠 수 없다")
    void publishedMetaCannotBeMutated() {
        Composition composition = composeTenantA();

        assertThatThrownBy(() -> composition.document().meta().put("발행처", "임의 수정"))
                .isInstanceOf(UnsupportedOperationException.class);
        assertThat(composition.document().meta()).containsOnlyKeys("대상");
    }

    @Test
    @DisplayName("넘긴 표지 지도를 나중에 고쳐도 조립된 문서는 변하지 않는다")
    void laterChangesToTheSourceMapDoNotLeakIn() {
        Map<String, String> meta = new LinkedHashMap<>();
        meta.put("대상", "김응시자");
        ReportComposer<SampleReport.Source> composer = new ReportComposer<>(
                SampleReport.registry(), BASE, Map.of(), Entitlements.unrestricted());

        Composition composition = composer.compose(SampleReport.Source.full(), "tenant-a",
                new DocumentHeader("리포트", "2026년", meta));
        meta.put("발행처", "나중에 끼워 넣기");

        assertThat(composition.document().meta()).containsOnlyKeys("대상");
    }
}
