package io.github.hjjang.reportcomposer.demo;

import io.github.hjjang.reportcomposer.compose.Composition;
import io.github.hjjang.reportcomposer.compose.CompositionNote;
import io.github.hjjang.reportcomposer.compose.DocumentHeader;
import io.github.hjjang.reportcomposer.compose.ReportComposer;
import io.github.hjjang.reportcomposer.render.PrintHtmlRenderer;
import io.github.hjjang.reportcomposer.render.ReportRenderer;
import io.github.hjjang.reportcomposer.render.WebHtmlRenderer;
import io.github.hjjang.reportcomposer.render.xlsx.XlsxRenderer;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 테넌트 셋을 설정만으로 만들어 세 형식으로 뽑는다.
 *
 * @author hjjang
 */
public final class ComposerDemo {

    private static final Path OUTPUT_DIR = Path.of("out");

    public static void main(String[] args) throws IOException {
        DiagnosisResult result = DiagnosisResult.sample();
        ReportComposer<DiagnosisResult> composer = new ReportComposer<>(
                DiagnosisSections.registry(),
                TenantCatalog.BASE,
                TenantCatalog.overlays(),
                TenantCatalog.entitlements());

        List<ReportRenderer> renderers =
                List.of(new WebHtmlRenderer(), new PrintHtmlRenderer(), new XlsxRenderer());

        System.out.println("공통 구성: " + String.join(" → ", TenantCatalog.BASE.sectionIds()));
        System.out.println("등록된 섹션 " + DiagnosisSections.registry().sectionIds().size() + "개 · "
                + "출력 형식 " + renderers.size() + "종\n");

        Files.createDirectories(OUTPUT_DIR);
        Map<String, Composition> compositions = new LinkedHashMap<>();
        for (String tenantId : TenantCatalog.overlays().keySet()) {
            Composition composition = composer.compose(result, tenantId,
                    header(result, tenantId));
            compositions.put(tenantId, composition);
            for (ReportRenderer renderer : renderers) {
                writeOut(renderer, composition, tenantId);
            }
        }
        System.out.println(report(compositions));
    }

    private static DocumentHeader header(DiagnosisResult result, String tenantId) {
        Map<String, String> meta = new LinkedHashMap<>();
        meta.put("대상", result.subjectName());
        meta.put("기간", result.period());
        meta.put("발행처", tenantId);
        return new DocumentHeader("진단 결과 리포트", result.period(), meta);
    }

    private static void writeOut(ReportRenderer renderer, Composition composition, String tenantId)
            throws IOException {
        Path target = OUTPUT_DIR.resolve(fileName(tenantId, renderer));
        try (OutputStream out = Files.newOutputStream(target)) {
            renderer.render(composition.document(), out);
        }
    }

    /** 형식 이름과 확장자가 같은 경우(xlsx)에는 한 번만 붙인다. */
    private static String fileName(String tenantId, ReportRenderer renderer) {
        return renderer.formatId().equals(renderer.fileExtension())
                ? "%s.%s".formatted(tenantId, renderer.fileExtension())
                : "%s.%s.%s".formatted(tenantId, renderer.formatId(), renderer.fileExtension());
    }

    private static String report(Map<String, Composition> compositions) {
        StringBuilder out = new StringBuilder();
        out.append("테넌트별 조립 결과\n").append("─".repeat(88)).append('\n');
        compositions.forEach((tenantId, composition) -> {
            out.append(pad(tenantId, 22))
                    .append(String.join(" → ", composition.document().sectionIds()))
                    .append('\n');
            for (CompositionNote note : composition.omissions()) {
                out.append(" ".repeat(22)).append("· ")
                        .append(note.sectionId()).append(" 빠짐 — ").append(note.reason()).append('\n');
            }
        });
        out.append("─".repeat(88)).append('\n');
        out.append("출력 파일: ").append(OUTPUT_DIR.toAbsolutePath()).append('\n');
        return out.toString();
    }

    private static String pad(String text, int width) {
        return text + " ".repeat(Math.max(0, width - text.length()));
    }
}
