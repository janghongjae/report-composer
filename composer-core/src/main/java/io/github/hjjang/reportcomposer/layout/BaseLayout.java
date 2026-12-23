package io.github.hjjang.reportcomposer.layout;

import java.util.List;

/**
 * 모든 테넌트가 공유하는 기본 구성.
 *
 * <p>새 요청이 들어와도 전체를 다시 만들지 않으려면, 공통을 먼저 세우고 변형을 그 위에 얹어야 한다.
 * 여기가 그 공통이다.
 *
 * @author hjjang
 */
public record BaseLayout(List<String> sectionIds) {

    public BaseLayout {
        sectionIds = List.copyOf(sectionIds);
    }

    public static BaseLayout of(String... sectionIds) {
        return new BaseLayout(List.of(sectionIds));
    }
}
