package io.github.hjjang.reportcomposer.compose;

import io.github.hjjang.reportcomposer.model.Metric;
import io.github.hjjang.reportcomposer.model.MetricSection;
import io.github.hjjang.reportcomposer.model.NarrativeSection;
import io.github.hjjang.reportcomposer.model.Section;
import io.github.hjjang.reportcomposer.model.TableSection;

import java.util.Map;

/**
 * 테넌트가 쓰는 말로 바꿔 놓는다.
 *
 * <p>같은 대상을 테넌트마다 다르게 부른다. 그때마다 섹션을 새로 만들면 내용이 같은 섹션이 여러 벌 생긴다.
 * 섹션은 하나로 두고 표현만 바꾼다.
 *
 * <p>바꾸는 것은 말이 들어가는 자리뿐이다. 제목, 문단, 표의 열 이름, 수치의 이름과 부가설명이 대상이고
 * 표의 행과 수치의 값은 건드리지 않는다. 데이터까지 치환하면 "응시자 3명"이 "지원자 3명"으로 바뀌는 정도를
 * 넘어, 사람 이름이나 자유 입력에 우연히 들어 있는 글자까지 바뀐다.
 *
 * @author hjjang
 */
final class TermSubstitution {

    private TermSubstitution() {
    }

    static String apply(String text, Map<String, String> terms) {
        if (text == null || terms.isEmpty()) {
            return text;
        }
        String replaced = text;
        for (Map.Entry<String, String> term : terms.entrySet()) {
            replaced = replaced.replace(term.getKey(), term.getValue());
        }
        return replaced;
    }

    /** 섹션 종류마다 글자가 들어 있는 자리가 달라, 종류별로 짚어 바꾼다. */
    static Section apply(Section section, Map<String, String> terms) {
        if (terms.isEmpty()) {
            return section;
        }
        Section renamed = section.withHeading(apply(section.heading(), terms));
        return switch (renamed) {
            case NarrativeSection narrative -> narrative.withParagraphs(
                    narrative.paragraphs().stream().map(text -> apply(text, terms)).toList());
            case TableSection table -> table.withColumns(
                    table.columns().stream().map(column -> apply(column, terms)).toList());
            case MetricSection metrics -> metrics.withMetrics(
                    metrics.metrics().stream()
                            .map(metric -> metric.withWording(
                                    apply(metric.label(), terms), apply(metric.note(), terms)))
                            .toList());
        };
    }
}
