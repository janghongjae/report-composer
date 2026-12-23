package io.github.hjjang.reportcomposer.render.xlsx;

import io.github.hjjang.reportcomposer.model.Metric;
import io.github.hjjang.reportcomposer.model.MetricSection;
import io.github.hjjang.reportcomposer.model.NarrativeSection;
import io.github.hjjang.reportcomposer.model.ReportDocument;
import io.github.hjjang.reportcomposer.model.TableSection;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 같은 모델이 엑셀로도 온전히 나오는지.
 *
 * @author hjjang
 */
class XlsxRendererTest {

    private final XlsxRenderer renderer = new XlsxRenderer();

    private ReportDocument document() {
        Map<String, String> meta = new LinkedHashMap<>();
        meta.put("대상", "대상 1");
        return new ReportDocument("진단 결과", "2026년", meta, List.of(
                new NarrativeSection("summary", "요약", List.of("요약 문단입니다.")),
                new MetricSection("metrics", "지표", List.of(new Metric("점수", "82", "상위 30%"))),
                new TableSection("items", "항목별 결과", List.of("항목", "점수"),
                        List.of(List.of("항목 1", "82"), List.of("항목 2", "75")))));
    }

    private Workbook open(ReportDocument document) throws Exception {
        return new XSSFWorkbook(new ByteArrayInputStream(renderer.renderToBytes(document)));
    }

    @Test
    @DisplayName("표는 별도 시트로 나가고 글과 수치는 한 시트에 모인다")
    void tablesGetTheirOwnSheet() throws Exception {
        try (Workbook workbook = open(document())) {
            List<String> sheetNames = new ArrayList<>();
            workbook.forEach(sheet -> sheetNames.add(sheet.getSheetName()));

            assertThat(sheetNames).containsExactly("리포트", "항목별 결과");

            Sheet items = workbook.getSheet("항목별 결과");
            assertThat(items.getRow(0).getCell(0).getStringCellValue()).isEqualTo("항목");
            assertThat(items.getRow(2).getCell(1).getStringCellValue()).isEqualTo("75");
        }
    }

    @Test
    @DisplayName("표지와 글·수치 섹션이 첫 시트에 순서대로 들어간다")
    void overviewSheetKeepsDocumentOrder() throws Exception {
        try (Workbook workbook = open(document())) {
            Sheet overview = workbook.getSheet("리포트");
            List<String> firstColumn = new ArrayList<>();
            overview.forEach(row -> {
                var cell = row.getCell(0);
                firstColumn.add(cell == null ? "" : cell.getStringCellValue());
            });

            assertThat(firstColumn).containsSubsequence("진단 결과", "대상", "요약", "지표", "점수");
        }
    }

    @Test
    @DisplayName("같은 제목의 표가 여러 개여도 시트 이름이 겹치지 않는다")
    void duplicateHeadingsGetDistinctSheets() throws Exception {
        ReportDocument document = new ReportDocument("리포트", null, Map.of(), List.of(
                new TableSection("a", "결과", List.of("열"), List.of(List.of("1"))),
                new TableSection("b", "결과", List.of("열"), List.of(List.of("2")))));

        try (Workbook workbook = open(document)) {
            List<String> sheetNames = new ArrayList<>();
            workbook.forEach(sheet -> sheetNames.add(sheet.getSheetName()));
            assertThat(sheetNames).containsExactly("리포트", "결과", "결과 (2)");
        }
    }

    @Test
    @DisplayName("테넌트가 바꾼 제목이 시트 이름에도 그대로 반영된다")
    void sheetNameFollowsTheHeading() throws Exception {
        ReportDocument document = new ReportDocument("리포트", null, Map.of(), List.of(
                new TableSection("items", "세부 항목 점수", List.of("항목"), List.of(List.of("1")))));

        try (Workbook workbook = open(document)) {
            assertThat(workbook.getSheetAt(1).getSheetName()).isEqualTo("세부 항목 점수");
        }
    }

    @Test
    @DisplayName("엑셀이 금지하는 글자가 제목에 있어도 시트가 만들어진다")
    void unsafeHeadingsAreSanitised() throws Exception {
        ReportDocument document = new ReportDocument("리포트", null, Map.of(), List.of(
                new TableSection("a", "결과[1]/상세", List.of("열"), List.of(List.of("1")))));

        try (Workbook workbook = open(document)) {
            assertThat(workbook.getNumberOfSheets()).isEqualTo(2);
            assertThat(workbook.getSheetAt(1).getSheetName()).doesNotContain("[").doesNotContain("/");
        }
    }
}
