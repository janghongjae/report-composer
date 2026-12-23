package io.github.hjjang.reportcomposer.model;

/**
 * 리포트를 이루는 한 덩어리.
 *
 * <p>출력 형식은 섹션의 종류만 알면 된다. 종류를 봉인해 두면 새 형식을 더할 때
 * 어떤 섹션을 빠뜨렸는지 컴파일 단계에서 드러난다.
 *
 * @author hjjang
 */
public sealed interface Section permits NarrativeSection, TableSection, MetricSection {

    /** 조립과 치환에 쓰이는 식별자. */
    String id();

    String heading();

    /** 제목만 바꾼 사본. 테넌트별 제목 치환에 쓴다. */
    Section withHeading(String heading);
}
