package io.github.hjjang.reportcomposer.render.xlsx;

import io.github.hjjang.reportcomposer.model.Metric;
import io.github.hjjang.reportcomposer.model.MetricSection;
import io.github.hjjang.reportcomposer.model.NarrativeSection;
import io.github.hjjang.reportcomposer.model.ReportDocument;
import io.github.hjjang.reportcomposer.model.Section;
import io.github.hjjang.reportcomposer.model.TableSection;
import io.github.hjjang.reportcomposer.render.ReportRenderer;
import org.apache.poi.ss.usermodel.BorderStyle;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.util.WorkbookUtil;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.IOException;
import java.io.OutputStream;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/**
 * 같은 리포트를 엑셀로 내보낸다.
 *
 * <p>표는 받는 쪽에서 다시 가공하는 경우가 많아 시트를 따로 준다.
 * 글로 된 섹션과 수치는 한 시트에 모아 문서의 흐름을 유지한다.
 *
 * <p>코어가 이 모듈을 모른다. 형식이 하나 더 필요해도 코어는 그대로 둔 채 이런 모듈을 더하면 된다.
 *
 * @author hjjang
 */
public class XlsxRenderer implements ReportRenderer {

    private static final String OVERVIEW_SHEET = "리포트";
    /** 엑셀 시트 이름 상한. */
    private static final int SHEET_NAME_LIMIT = 31;

    @Override
    public String formatId() {
        return "xlsx";
    }

    @Override
    public String fileExtension() {
        return "xlsx";
    }

    @Override
    public void render(ReportDocument document, OutputStream out) throws IOException {
        try (Workbook workbook = new XSSFWorkbook()) {
            Styles styles = new Styles(workbook);
            Sheet overview = workbook.createSheet(OVERVIEW_SHEET);
            int cursor = writeHeader(overview, document, styles);

            Set<String> usedSheetNames = new LinkedHashSet<>();
            usedSheetNames.add(OVERVIEW_SHEET);
            for (Section section : document.sections()) {
                switch (section) {
                    case TableSection table ->
                            writeTableSheet(workbook, table, styles, usedSheetNames);
                    case NarrativeSection narrative ->
                            cursor = writeNarrative(overview, narrative, cursor, styles);
                    case MetricSection metrics ->
                            cursor = writeMetrics(overview, metrics, cursor, styles);
                }
            }
            overview.setColumnWidth(0, 22 * 256);
            overview.setColumnWidth(1, 52 * 256);
            overview.setColumnWidth(2, 28 * 256);
            workbook.write(out);
        }
    }

    private int writeHeader(Sheet sheet, ReportDocument document, Styles styles) {
        int cursor = 0;
        cell(sheet, cursor++, 0, document.title(), styles.title);
        if (document.subtitle() != null && !document.subtitle().isEmpty()) {
            cell(sheet, cursor++, 0, document.subtitle(), styles.muted);
        }
        cursor++;
        for (Map.Entry<String, String> entry : document.meta().entrySet()) {
            Row row = sheet.createRow(cursor++);
            write(row, 0, entry.getKey(), styles.muted);
            write(row, 1, entry.getValue(), styles.plain);
        }
        return cursor + 1;
    }

    private int writeNarrative(Sheet sheet, NarrativeSection narrative, int cursor, Styles styles) {
        int at = cursor;
        cell(sheet, at++, 0, narrative.heading(), styles.heading);
        for (String paragraph : narrative.paragraphs()) {
            cell(sheet, at++, 0, paragraph, styles.plain);
        }
        return at + 1;
    }

    private int writeMetrics(Sheet sheet, MetricSection metrics, int cursor, Styles styles) {
        int at = cursor;
        cell(sheet, at++, 0, metrics.heading(), styles.heading);
        for (Metric metric : metrics.metrics()) {
            Row row = sheet.createRow(at++);
            write(row, 0, metric.label(), styles.muted);
            write(row, 1, metric.value(), styles.plain);
            if (metric.note() != null && !metric.note().isEmpty()) {
                write(row, 2, metric.note(), styles.muted);
            }
        }
        return at + 1;
    }

    private void writeTableSheet(Workbook workbook, TableSection table, Styles styles,
                                 Set<String> usedSheetNames) {
        Sheet sheet = workbook.createSheet(uniqueSheetName(table.heading(), usedSheetNames));
        Row header = sheet.createRow(0);
        for (int column = 0; column < table.columns().size(); column++) {
            write(header, column, table.columns().get(column), styles.tableHeader);
        }
        int rowIndex = 1;
        for (var values : table.rows()) {
            Row row = sheet.createRow(rowIndex++);
            for (int column = 0; column < values.size(); column++) {
                write(row, column, values.get(column), styles.bordered);
            }
        }
        for (int column = 0; column < table.columns().size(); column++) {
            sheet.autoSizeColumn(column);
        }
        sheet.createFreezePane(0, 1);
    }

    /** 엑셀이 허용하는 시트 이름으로 다듬고, 같은 이름이 겹치면 번호를 붙인다. */
    private String uniqueSheetName(String heading, Set<String> used) {
        String safe = WorkbookUtil.createSafeSheetName(heading);
        if (safe.length() > SHEET_NAME_LIMIT) {
            safe = safe.substring(0, SHEET_NAME_LIMIT);
        }
        String candidate = safe;
        int suffix = 2;
        while (!used.add(candidate)) {
            String numbered = " (" + suffix++ + ")";
            int keep = Math.min(safe.length(), SHEET_NAME_LIMIT - numbered.length());
            candidate = safe.substring(0, keep) + numbered;
        }
        return candidate;
    }

    private void cell(Sheet sheet, int rowIndex, int column, String value, CellStyle style) {
        write(sheet.createRow(rowIndex), column, value, style);
    }

    private void write(Row row, int column, String value, CellStyle style) {
        Cell cell = row.createCell(column);
        cell.setCellValue(value == null ? "" : value);
        cell.setCellStyle(style);
    }

    /**
     * 통합 문서 하나에서 쓰는 서식 묶음.
     *
     * <p>엑셀은 서식 개수에 상한이 있어, 셀마다 새로 만들면 큰 문서에서 터진다.
     */
    private static final class Styles {

        private final CellStyle title;
        private final CellStyle heading;
        private final CellStyle tableHeader;
        private final CellStyle muted;
        private final CellStyle plain;
        private final CellStyle bordered;

        private Styles(Workbook workbook) {
            Font titleFont = workbook.createFont();
            titleFont.setBold(true);
            titleFont.setFontHeightInPoints((short) 16);
            title = workbook.createCellStyle();
            title.setFont(titleFont);

            Font headingFont = workbook.createFont();
            headingFont.setBold(true);
            headingFont.setFontHeightInPoints((short) 12);
            heading = workbook.createCellStyle();
            heading.setFont(headingFont);

            Font mutedFont = workbook.createFont();
            mutedFont.setColor(IndexedColors.GREY_50_PERCENT.getIndex());
            muted = workbook.createCellStyle();
            muted.setFont(mutedFont);

            plain = workbook.createCellStyle();
            plain.setWrapText(true);

            bordered = workbook.createCellStyle();
            applyBorders(bordered);

            Font headerFont = workbook.createFont();
            headerFont.setBold(true);
            tableHeader = workbook.createCellStyle();
            tableHeader.setFont(headerFont);
            tableHeader.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex());
            tableHeader.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            applyBorders(tableHeader);
        }

        private void applyBorders(CellStyle style) {
            style.setBorderTop(BorderStyle.THIN);
            style.setBorderBottom(BorderStyle.THIN);
            style.setBorderLeft(BorderStyle.THIN);
            style.setBorderRight(BorderStyle.THIN);
        }
    }
}
