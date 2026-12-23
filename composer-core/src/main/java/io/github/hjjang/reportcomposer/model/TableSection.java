package io.github.hjjang.reportcomposer.model;

import java.util.List;

/**
 * 표로 이루어진 섹션.
 *
 * @author hjjang
 */
public record TableSection(String id, String heading, List<String> columns, List<List<String>> rows)
        implements Section {

    public TableSection {
        columns = List.copyOf(columns);
        rows = rows.stream().map(List::copyOf).toList();
        for (List<String> row : rows) {
            if (row.size() != columns.size()) {
                throw new IllegalArgumentException(
                        "[composer] 열 수가 맞지 않습니다. 열 %d개, 행 %d칸".formatted(columns.size(), row.size()));
            }
        }
    }

    @Override
    public Section withHeading(String heading) {
        return new TableSection(id, heading, columns, rows);
    }

    public TableSection withColumns(List<String> columns) {
        return new TableSection(id, heading, columns, rows);
    }
}
