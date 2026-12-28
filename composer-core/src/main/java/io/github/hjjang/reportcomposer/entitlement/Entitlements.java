package io.github.hjjang.reportcomposer.entitlement;

/**
 * 테넌트가 어떤 기능을 쓸 수 있는지.
 *
 * <p>유료로 파는 구성 요소를 구성 파일에서만 막으면, 설정을 잘못 건드렸을 때 그대로 나간다.
 * 권한을 조립 단계의 독립된 관문으로 두면 구성과 과금이 서로를 덮지 않는다.
 *
 * @author hjjang
 */
@FunctionalInterface
public interface Entitlements {

    boolean allows(String tenantId, String feature);

    /**
     * 등록된 테넌트인지.
     *
     * <p>모르는 테넌트에 기본 거부를 적용하면, 오타 하나로 유료 섹션이 통째로 빠진 리포트가
     * 예외 없이 만들어진다. 권한이 없는 것과 존재하지 않는 것은 다르게 다뤄야 한다.
     *
     * <p>기본값은 참이다. 테넌트 목록을 들고 있지 않은 구현은 가려낼 방법이 없다.
     */
    default boolean knows(String tenantId) {
        return true;
    }

    /** 아무 제약도 두지 않는다. 권한 개념이 없는 환경에서 쓴다. */
    static Entitlements unrestricted() {
        return (tenantId, feature) -> true;
    }
}
