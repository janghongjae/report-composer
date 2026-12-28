package io.github.hjjang.reportcomposer;

import io.github.hjjang.reportcomposer.compose.DocumentHeader;
import io.github.hjjang.reportcomposer.compose.ReportComposer;
import io.github.hjjang.reportcomposer.entitlement.Entitlements;
import io.github.hjjang.reportcomposer.entitlement.FeatureMatrix;
import io.github.hjjang.reportcomposer.layout.BaseLayout;
import io.github.hjjang.reportcomposer.layout.LayoutOverlay;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * 설정이 틀렸을 때 조용히 이상한 문서를 내놓지 않는지.
 *
 * <p>가장 나쁜 실패는 문서가 만들어지긴 하는데 내용이 어긋나 있는 것이다.
 * 고객사에 나간 뒤에야 발견된다.
 *
 * @author hjjang
 */
class ConfigurationGuardTest {

    private static final BaseLayout BASE =
            BaseLayout.of("summary", "metrics", "items", "detail", "comments", "appendix");

    private ReportComposer<SampleReport.Source> composerWith(Map<String, LayoutOverlay> overlays,
                                                             Entitlements entitlements) {
        return new ReportComposer<>(SampleReport.registry(), BASE, overlays, entitlements);
    }

    @Test
    @DisplayName("치환 대상이 이미 공통에 있으면 같은 섹션이 두 벌이 되므로 조립기를 만들 때 막는다")
    void replacingIntoAnExistingSectionIsRejected() {
        Map<String, LayoutOverlay> overlays = Map.of("tenant-a",
                LayoutOverlay.builder().replace("summary", "metrics").build());

        assertThatThrownBy(() -> composerWith(overlays, Entitlements.unrestricted()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("tenant-a")
                .hasMessageContaining("metrics");
    }

    @Test
    @DisplayName("순서 재지정에 같은 섹션이 두 번 들어와도 막는다")
    void repeatedSectionInRequestedOrderIsRejected() {
        Map<String, LayoutOverlay> overlays = Map.of("tenant-b",
                LayoutOverlay.builder().order("items", "items", "summary").build());

        assertThatThrownBy(() -> composerWith(overlays, Entitlements.unrestricted()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("tenant-b")
                .hasMessageContaining("items");
    }

    @Test
    @DisplayName("치환한 섹션을 함께 빼면 중복이 아니므로 통과한다")
    void replacingAndRemovingTheOriginalIsFine() {
        Map<String, LayoutOverlay> overlays = Map.of("tenant-c",
                LayoutOverlay.builder().replace("summary", "metrics").remove("metrics").build());

        // summary -> metrics 로 바뀌고 본래의 metrics 는 빠지므로 한 벌만 남는다.
        assertThat(composerWith(overlays, Entitlements.unrestricted())
                .compose(SampleReport.Source.full(), "tenant-c", DocumentHeader.of("제목", "부제"))
                .document().sectionIds())
                .containsExactly("items", "detail", "comments", "appendix");
    }

    @Test
    @DisplayName("등록되지 않은 테넌트로 조립하면 터뜨린다 — 오타가 기본 거부에 묻히지 않게")
    void unknownTenantIsRejected() {
        FeatureMatrix matrix = FeatureMatrix.builder()
                .grant("tenant-a", SampleReport.PREMIUM_DETAIL)
                .build();
        ReportComposer<SampleReport.Source> composer = composerWith(Map.of(), matrix);

        assertThatThrownBy(() -> composer.compose(
                SampleReport.Source.full(), "tenant-A", DocumentHeader.of("제목", "부제")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("tenant-A");
    }

    @Test
    @DisplayName("유료 기능이 없는 테넌트는 등록해 두면 정상 조립된다")
    void knownTenantWithoutFeaturesStillComposes() {
        FeatureMatrix matrix = FeatureMatrix.builder()
                .grant("paid", SampleReport.PREMIUM_DETAIL)
                .known("free")
                .build();
        ReportComposer<SampleReport.Source> composer = composerWith(Map.of(), matrix);

        assertThat(composer.compose(SampleReport.Source.full(), "free",
                        DocumentHeader.of("제목", "부제")).document().sectionIds())
                .doesNotContain("detail")
                .contains("summary");
    }

    @Test
    @DisplayName("권한 개념이 없는 환경에서는 테넌트를 가리지 않는다")
    void unrestrictedEntitlementsKnowEveryTenant() {
        ReportComposer<SampleReport.Source> composer =
                composerWith(Map.of(), Entitlements.unrestricted());

        assertThat(composer.compose(SampleReport.Source.full(), "아무개",
                DocumentHeader.of("제목", "부제")).document().sectionIds()).isNotEmpty();
    }
}
