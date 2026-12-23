package io.github.hjjang.reportcomposer.demo;

import io.github.hjjang.reportcomposer.model.Metric;
import io.github.hjjang.reportcomposer.model.MetricSection;
import io.github.hjjang.reportcomposer.model.NarrativeSection;
import io.github.hjjang.reportcomposer.model.Section;
import io.github.hjjang.reportcomposer.model.TableSection;
import io.github.hjjang.reportcomposer.section.SectionRegistry;
import io.github.hjjang.reportcomposer.section.SectionSource;

import java.util.List;

/**
 * 쓸 수 있는 섹션을 한곳에 등록한다.
 *
 * <p>테넌트가 늘어도 여기는 늘지 않는다. 여기에 섹션이 느는 것은 새 내용이 생겼을 때뿐이다.
 *
 * @author hjjang
 */
final class DiagnosisSections {

    static final String FEATURE_TREND = "trend-section";
    static final String FEATURE_RECOMMENDATION = "recommendation-section";

    private DiagnosisSections() {
    }

    static SectionRegistry<DiagnosisResult> registry() {
        return SectionRegistry.<DiagnosisResult>of(
                overview(), briefOverview(), scores(), itemBreakdown(),
                trend(), recommendation(), comments(), appendix());
    }

    private static SectionSource<DiagnosisResult> overview() {
        return source("overview", null, result -> new NarrativeSection("overview", "종합 요약", List.of(
                "%s의 %s 진단 결과입니다. 종합 점수는 %d점이며 등급은 %s입니다."
                        .formatted(result.subjectName(), result.period(), result.totalScore(), result.grade()),
                "전체 응시자 가운데 상위 %.0f%%에 해당합니다."
                        .formatted((1 - result.percentile()) * 100))));
    }

    /** 표지 한 장으로 끝내려는 테넌트가 종합 요약 대신 쓴다. */
    private static SectionSource<DiagnosisResult> briefOverview() {
        return source("briefOverview", null, result -> new NarrativeSection("briefOverview", "요약", List.of(
                "%s · %s · %d점 (%s)".formatted(
                        result.subjectName(), result.period(), result.totalScore(), result.grade()))));
    }

    private static SectionSource<DiagnosisResult> scores() {
        return source("scores", null, result -> new MetricSection("scores", "핵심 지표", List.of(
                Metric.of("종합 점수", result.totalScore() + "점"),
                new Metric("등급", result.grade(), "5단계 기준"),
                new Metric("백분위", "상위 %.0f%%".formatted((1 - result.percentile()) * 100),
                        "응시자 전체 대비"))));
    }

    private static SectionSource<DiagnosisResult> itemBreakdown() {
        return source("itemBreakdown", null, result -> new TableSection("itemBreakdown", "항목별 결과",
                List.of("항목", "응시자 점수", "평균", "판정"),
                result.items().stream()
                        .map(item -> List.of(item.name(), String.valueOf(item.score()),
                                String.valueOf(item.average()), item.note()))
                        .toList()));
    }

    private static SectionSource<DiagnosisResult> trend() {
        return source("trend", FEATURE_TREND, result -> result.trend().isEmpty() ? null
                : new TableSection("trend", "회차별 추이", List.of("회차", "종합 점수"),
                        result.trend().stream()
                                .map(point -> List.of(point.period(), String.valueOf(point.score())))
                                .toList()));
    }

    private static SectionSource<DiagnosisResult> recommendation() {
        return source("recommendation", FEATURE_RECOMMENDATION,
                result -> new NarrativeSection("recommendation", "권고 사항", List.of(
                        "평균을 밑도는 항목을 중심으로 후속 점검을 권고합니다.",
                        "회차별 추이가 상승 중이므로 현재 방향을 유지하는 것이 좋습니다.")));
    }

    private static SectionSource<DiagnosisResult> comments() {
        return source("comments", null, result -> result.comments().isEmpty() ? null
                : new NarrativeSection("comments", "검토 의견", result.comments()));
    }

    private static SectionSource<DiagnosisResult> appendix() {
        return source("appendix", null, result -> new NarrativeSection("appendix", "산출 기준", List.of(
                "각 항목은 100점 만점으로 환산합니다.",
                "등급은 종합 점수를 5단계로 나눈 값입니다.")));
    }

    private static SectionSource<DiagnosisResult> source(
            String id, String feature, java.util.function.Function<DiagnosisResult, Section> body) {
        return new SectionSource<>() {
            @Override
            public String sectionId() {
                return id;
            }

            @Override
            public String requiredFeature() {
                return feature;
            }

            @Override
            public Section build(DiagnosisResult result) {
                return body.apply(result);
            }
        };
    }
}
