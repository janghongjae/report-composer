package io.github.hjjang.reportcomposer.demo;

import java.util.List;

/**
 * 리포트를 만들 원본 데이터.
 *
 * <p>테넌트가 몇이든 원본은 하나다. 테넌트마다 원본을 따로 만들기 시작하면
 * 같은 값을 여러 군데서 계산하게 되고, 한쪽만 고쳐지는 일이 생긴다.
 *
 * @author hjjang
 */
record DiagnosisResult(
        String subjectName,
        String period,
        int totalScore,
        String grade,
        double percentile,
        List<ItemScore> items,
        List<TrendPoint> trend,
        List<String> comments) {

    record ItemScore(String name, int score, int average, String note) {
    }

    record TrendPoint(String period, int score) {
    }

    static DiagnosisResult sample() {
        return new DiagnosisResult("대상 A", "2026년 상반기", 82, "B", 0.71,
                List.of(
                        new ItemScore("형식 요건", 94, 88, "기준 충족"),
                        new ItemScore("수치 일치", 88, 79, "기준 충족"),
                        new ItemScore("항목 분류", 76, 74, "보통"),
                        new ItemScore("맥락 판단", 71, 73, "평균 이하"),
                        new ItemScore("의도 추론", 68, 70, "평균 이하")),
                List.of(
                        new TrendPoint("2025 상반기", 74),
                        new TrendPoint("2025 하반기", 78),
                        new TrendPoint("2026 상반기", 82)),
                List.of(
                        "응시자는 형식 요건과 수치 일치에서 안정적인 결과를 보였습니다.",
                        "맥락 판단과 의도 추론은 평균을 밑돌아 보완이 필요합니다."));
    }
}
