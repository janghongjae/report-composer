package io.github.hjjang.reportcomposer;

import io.github.hjjang.reportcomposer.compose.Composition;
import io.github.hjjang.reportcomposer.compose.DocumentHeader;
import io.github.hjjang.reportcomposer.compose.ReportComposer;
import io.github.hjjang.reportcomposer.entitlement.Entitlements;
import io.github.hjjang.reportcomposer.layout.BaseLayout;
import io.github.hjjang.reportcomposer.layout.LayoutOverlay;
import io.github.hjjang.reportcomposer.model.ReportDocument;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 용어 치환의 두 가지 경계 — 적용 순서와, 말과 데이터의 구분.
 *
 * <p>둘 다 README가 내건 약속이다. 순서가 고정되지 않으면 같은 설정이 다른 리포트를 내고,
 * 데이터까지 치환하면 사람 이름이 바뀐다.
 *
 * @author hjjang
 */
class TermBoundaryTest {

    private static final BaseLayout BASE =
            BaseLayout.of("summary", "metrics", "items", "detail", "comments", "appendix");

    private ReportDocument composeWith(LayoutOverlay overlay, DocumentHeader header) {
        ReportComposer<SampleReport.Source> composer = new ReportComposer<>(
                SampleReport.registry(), BASE, Map.of("tenant-a", overlay), Entitlements.unrestricted());
        Composition composition =
                composer.compose(SampleReport.Source.full(), "tenant-a", header);
        return composition.document();
    }

    private static LayoutOverlay chained(String first, String firstTo, String second, String secondTo) {
        return LayoutOverlay.builder()
                .term(first, firstTo)
                .term(second, secondTo)
                .build();
    }

    @Test
    @DisplayName("치환은 선언한 순서대로 적용된다 — 앞 규칙의 결과에 뒤 규칙이 다시 걸린다")
    void termsApplyInDeclaredOrder() {
        LayoutOverlay forward = chained("응시자", "지원자", "지원자", "후보자");

        ReportDocument document = composeWith(forward,
                new DocumentHeader("응시자 리포트", "2026년", Map.of()));

        // 응시자 -> 지원자 -> 후보자. 순서가 버려지면 "지원자"에서 멈춘다.
        assertThat(document.title()).isEqualTo("후보자 리포트");
    }

    @Test
    @DisplayName("선언 순서를 뒤집으면 결과도 뒤집힌다 — 순서가 결과를 정한다는 뜻")
    void reversedDeclarationGivesTheOtherResult() {
        LayoutOverlay reversed = chained("지원자", "후보자", "응시자", "지원자");

        ReportDocument document = composeWith(reversed,
                new DocumentHeader("응시자 리포트", "2026년", Map.of()));

        // 지원자 규칙이 먼저 도는데 그때는 "응시자"뿐이라 걸리지 않는다. 뒤 규칙만 적용된다.
        assertThat(document.title()).isEqualTo("지원자 리포트");
    }

    @Test
    @DisplayName("변형은 선언 순서를 그대로 들고 있다")
    void overlayKeepsDeclarationOrder() {
        LayoutOverlay overlay = LayoutOverlay.builder()
                .term("가", "나")
                .term("다", "라")
                .term("마", "바")
                .term("사", "아")
                .build();

        // 불변 맵으로 복사하면서 순서를 버리면 여기서 깨진다.
        // 순서가 흐트러져도 같은 JVM 안에서는 늘 같은 순서라, 반복 호출로는 드러나지 않는다.
        assertThat(overlay.terms().keySet()).containsExactly("가", "다", "마", "사");
    }

    @Test
    @DisplayName("표지 meta의 라벨은 바뀌고 값은 그대로다 — 값에는 사람 이름이 들어온다")
    void metaLabelsAreWordingButValuesAreData() {
        Map<String, String> meta = new LinkedHashMap<>();
        meta.put("응시자", "김응시자");
        meta.put("기간", "2026-01");
        LayoutOverlay overlay = LayoutOverlay.builder().term("응시자", "지원자").build();

        ReportDocument document =
                composeWith(overlay, new DocumentHeader("응시자 리포트", "2026년", meta));

        assertThat(document.meta()).containsEntry("지원자", "김응시자");
        assertThat(document.meta()).doesNotContainValue("김지원자");
        assertThat(document.meta()).containsEntry("기간", "2026-01");
    }

    @Test
    @DisplayName("부제는 호출자가 넘긴 값이라 건드리지 않는다")
    void subtitleIsLeftAlone() {
        LayoutOverlay overlay = LayoutOverlay.builder().term("2026", "이천이십육").build();

        ReportDocument document =
                composeWith(overlay, new DocumentHeader("리포트", "2026년", Map.of()));

        assertThat(document.subtitle()).isEqualTo("2026년");
    }
}
