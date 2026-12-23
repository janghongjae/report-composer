package io.github.hjjang.reportcomposer.section;

import io.github.hjjang.reportcomposer.model.Section;

/**
 * 원본 데이터에서 섹션 하나를 만들어 내는 자리.
 *
 * <p>테넌트가 늘어나도 여기를 고치지 않는다. 테넌트는 어떤 섹션을 어떤 순서로 쓸지만 고른다.
 *
 * @param <S> 리포트를 만들 원본 데이터
 *
 * @author hjjang
 */
public interface SectionSource<S> {

    String sectionId();

    /**
     * 이 섹션을 쓰려면 테넌트가 가지고 있어야 할 기능.
     *
     * @return 제약이 없으면 {@code null}
     */
    default String requiredFeature() {
        return null;
    }

    /**
     * @return 담을 내용이 없으면 {@code null}. 빈 섹션을 내보내지 않기 위한 장치다
     */
    Section build(S source);
}
