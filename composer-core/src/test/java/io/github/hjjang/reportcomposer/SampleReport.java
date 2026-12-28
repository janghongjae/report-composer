package io.github.hjjang.reportcomposer;

import io.github.hjjang.reportcomposer.model.Metric;
import io.github.hjjang.reportcomposer.model.MetricSection;
import io.github.hjjang.reportcomposer.model.NarrativeSection;
import io.github.hjjang.reportcomposer.model.Section;
import io.github.hjjang.reportcomposer.model.TableSection;
import io.github.hjjang.reportcomposer.section.SectionRegistry;
import io.github.hjjang.reportcomposer.section.SectionSource;

import java.util.List;

/**
 * 테스트가 함께 쓰는 원본 데이터와 섹션 모음.
 *
 * @author hjjang
 */
final class SampleReport {

    /** 리포트를 만들 원본. */
    record Source(String subject, List<String> comments, List<List<String>> itemRows) {

        static Source full() {
            return new Source("대상 1", List.of("응시자 전반 평가입니다.", "추가 의견."),
                    List.of(List.of("항목 1", "82"), List.of("항목 2", "— ")));
        }

        static Source withoutComments() {
            return new Source("대상 1", List.of(), List.of(List.of("항목 1", "82")));
        }
    }

    static final String PREMIUM_DETAIL = "premium-detail";

    private SampleReport() {
    }

    static SectionRegistry<Source> registry() {
        return SectionRegistry.<Source>of(
                narrative("summary", "요약", source -> List.of("응시자 " + source.subject() + "의 요약입니다."), null),
                metrics(),
                items(),
                narrative("detail", "상세 분석",
                        source -> List.of("응시자별 상세 분석입니다."), PREMIUM_DETAIL),
                narrative("appendix", "부록", source -> List.of("부록 내용."), null),
                narrative("altSummary", "요약 (간이)", source -> List.of("간이 요약입니다."), null),
                narrative("comments", "코멘트", Source::comments, null),
                broken());
    }

    private static SectionSource<Source> narrative(String id, String heading,
                                                   java.util.function.Function<Source, List<String>> body,
                                                   String feature) {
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
            public Section build(Source source) {
                List<String> paragraphs = body.apply(source);
                return paragraphs.isEmpty() ? null : new NarrativeSection(id, heading, paragraphs);
            }
        };
    }

    /** 조립 도중 터지는 섹션. 예외 격리 정책을 확인하는 데 쓴다. */
    private static SectionSource<Source> broken() {
        return new SectionSource<>() {
            @Override
            public String sectionId() {
                return "broken";
            }

            @Override
            public Section build(Source source) {
                throw new IllegalStateException("원본에서 값을 찾지 못함");
            }
        };
    }

    private static SectionSource<Source> metrics() {
        return new SectionSource<>() {
            @Override
            public String sectionId() {
                return "metrics";
            }

            @Override
            public Section build(Source source) {
                return new MetricSection("metrics", "지표",
                        List.of(Metric.of("응시자 점수", "82"), new Metric("등급", "B", "상위 30%")));
            }
        };
    }

    private static SectionSource<Source> items() {
        return new SectionSource<>() {
            @Override
            public String sectionId() {
                return "items";
            }

            @Override
            public Section build(Source source) {
                return new TableSection("items", "항목별 결과",
                        List.of("항목", "응시자 점수"), source.itemRows());
            }
        };
    }
}
