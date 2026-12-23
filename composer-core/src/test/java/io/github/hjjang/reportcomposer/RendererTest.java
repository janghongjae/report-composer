package io.github.hjjang.reportcomposer;

import io.github.hjjang.reportcomposer.compose.DocumentHeader;
import io.github.hjjang.reportcomposer.compose.ReportComposer;
import io.github.hjjang.reportcomposer.entitlement.Entitlements;
import io.github.hjjang.reportcomposer.layout.BaseLayout;
import io.github.hjjang.reportcomposer.model.NarrativeSection;
import io.github.hjjang.reportcomposer.model.ReportDocument;
import io.github.hjjang.reportcomposer.render.PrintHtmlRenderer;
import io.github.hjjang.reportcomposer.render.ReportRenderer;
import io.github.hjjang.reportcomposer.render.WebHtmlRenderer;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 한 모델에서 나온 출력이 형식마다 같은 내용을 담는지.
 *
 * @author hjjang
 */
class RendererTest {

    private ReportDocument sampleDocument() {
        ReportComposer<SampleReport.Source> composer = new ReportComposer<>(
                SampleReport.registry(),
                BaseLayout.of("summary", "metrics", "items", "comments"),
                Map.of(), Entitlements.unrestricted());
        return composer.compose(SampleReport.Source.full(), "t",
                DocumentHeader.of("진단 결과", "2026년 상반기")).document();
    }

    private String renderText(ReportRenderer renderer, ReportDocument document) {
        return new String(renderer.renderToBytes(document), StandardCharsets.UTF_8);
    }

    @Test
    @DisplayName("웹과 인쇄용이 같은 섹션을 담는다 — 다른 것은 스타일뿐이다")
    void bothHtmlFormatsCarryTheSameSections() {
        ReportDocument document = sampleDocument();
        String web = renderText(new WebHtmlRenderer(), document);
        String print = renderText(new PrintHtmlRenderer(), document);

        for (String heading : List.of("요약", "지표", "항목별 결과", "코멘트")) {
            assertThat(web).contains(heading);
            assertThat(print).contains(heading);
        }
        assertThat(web).contains("진단 결과").contains("82");
        assertThat(print).contains("진단 결과").contains("82");
    }

    @Test
    @DisplayName("인쇄용에는 쪽 설정과 쪽 나눔 방지가 들어간다")
    void printFormatCarriesPageRules() {
        String print = renderText(new PrintHtmlRenderer(), sampleDocument());

        assertThat(print).contains("@page").contains("size: A4");
        assertThat(print).contains("break-inside: avoid");
        assertThat(renderText(new WebHtmlRenderer(), sampleDocument())).doesNotContain("@page");
    }

    @Test
    @DisplayName("본문에 섞인 꺾쇠와 따옴표가 마크업을 깨뜨리지 않는다")
    void markupCharactersAreEscaped() {
        ReportDocument document = new ReportDocument("제목 <script>", null, Map.of(),
                List.of(new NarrativeSection("s", "본문 & 주석",
                        List.of("<b>굵게</b> 하려는 \"시도\""))));

        String web = renderText(new WebHtmlRenderer(), document);

        assertThat(web).contains("&lt;script&gt;").doesNotContain("<script>");
        assertThat(web).contains("&lt;b&gt;굵게&lt;/b&gt;").contains("&quot;시도&quot;");
        assertThat(web).contains("본문 &amp; 주석");
    }

    @Test
    @DisplayName("형식마다 식별자와 확장자가 정해져 있다")
    void everyFormatDeclaresItself() {
        assertThat(new WebHtmlRenderer().formatId()).isEqualTo("web");
        assertThat(new PrintHtmlRenderer().formatId()).isEqualTo("print");
        assertThat(new WebHtmlRenderer().fileExtension()).isEqualTo("html");
    }
}
