package io.github.hjjang.reportcomposer;

import io.github.hjjang.reportcomposer.compose.Composition;
import io.github.hjjang.reportcomposer.compose.CompositionNote;
import io.github.hjjang.reportcomposer.compose.DocumentHeader;
import io.github.hjjang.reportcomposer.compose.ReportComposer;
import io.github.hjjang.reportcomposer.compose.SectionFailurePolicy;
import io.github.hjjang.reportcomposer.entitlement.Entitlements;
import io.github.hjjang.reportcomposer.layout.BaseLayout;
import io.github.hjjang.reportcomposer.layout.LayoutOverlay;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * 섹션 하나가 터졌을 때 무엇을 할지는 호출자가 정한다는 점의 검증.
 *
 * <p>정답이 하나가 아니다. 완결성이 중요하면 전체를 실패시키는 쪽이 낫고,
 * 대량 발행이라면 한 건 때문에 나머지가 멈추지 않는 쪽이 낫다.
 *
 * @author hjjang
 */
class SectionFailureTest {

    /** 터지는 섹션을 중간에 끼워 둔다. 앞뒤 섹션이 어떻게 되는지 함께 본다. */
    private static final BaseLayout BASE =
            BaseLayout.of("summary", "broken", "items", "appendix");

    private ReportComposer<SampleReport.Source> composerWith(SectionFailurePolicy policy) {
        return new ReportComposer<>(SampleReport.registry(), BASE, Map.<String, LayoutOverlay>of(),
                Entitlements.unrestricted(), policy);
    }

    private Composition compose(ReportComposer<SampleReport.Source> composer) {
        return composer.compose(SampleReport.Source.full(), "tenant-a",
                DocumentHeader.of("제목", "부제"));
    }

    @Test
    @DisplayName("기본값은 전체 실패 — 섹션이 빠진 문서가 나가는 쪽이 더 나쁠 수 있다")
    void failFastIsTheDefault() {
        ReportComposer<SampleReport.Source> composer = new ReportComposer<>(
                SampleReport.registry(), BASE, Map.of(), Entitlements.unrestricted());

        assertThatThrownBy(() -> compose(composer))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("tenant-a")
                .hasMessageContaining("broken")
                .hasRootCauseMessage("원본에서 값을 찾지 못함");
    }

    @Test
    @DisplayName("격리를 고르면 터진 섹션만 빠지고 나머지는 그대로 간다")
    void isolateKeepsTheRestOfTheReport() {
        Composition composition = compose(composerWith(SectionFailurePolicy.ISOLATE));

        assertThat(composition.document().sectionIds())
                .containsExactly("summary", "items", "appendix");
    }

    @Test
    @DisplayName("터져서 빠진 것은 규칙대로 빠진 것과 구분해 남긴다")
    void failureIsRecordedApartFromRuleBasedOmission() {
        Composition composition = compose(composerWith(SectionFailurePolicy.ISOLATE));

        assertThat(composition.failures())
                .singleElement()
                .satisfies(note -> {
                    assertThat(note.sectionId()).isEqualTo("broken");
                    assertThat(note.outcome()).isEqualTo(CompositionNote.Outcome.FAILED);
                    assertThat(note.reason()).contains("원본에서 값을 찾지 못함");
                });
    }

    @Test
    @DisplayName("터진 섹션이 있으면 완결된 문서가 아니다 — 발행 전에 이걸 보라고 둔 값이다")
    void compositionIsNotCompleteWhenSomethingFailed() {
        assertThat(compose(composerWith(SectionFailurePolicy.ISOLATE)).complete()).isFalse();
    }

    @Test
    @DisplayName("규칙대로 빠진 것만 있으면 완결로 본다")
    void ruleBasedOmissionDoesNotMakeItIncomplete() {
        ReportComposer<SampleReport.Source> composer = new ReportComposer<>(
                SampleReport.registry(), BaseLayout.of("summary", "comments"),
                Map.of(), Entitlements.unrestricted(), SectionFailurePolicy.ISOLATE);

        // 코멘트가 없는 원본이라 comments 섹션은 규칙대로 빠진다.
        Composition composition = composer.compose(SampleReport.Source.withoutComments(),
                "tenant-a", DocumentHeader.of("제목", "부제"));

        assertThat(composition.omissions()).hasSize(1);
        assertThat(composition.failures()).isEmpty();
        assertThat(composition.complete()).isTrue();
    }
}
