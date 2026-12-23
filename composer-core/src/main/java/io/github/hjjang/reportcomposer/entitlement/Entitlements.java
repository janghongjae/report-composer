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

    /** 아무 제약도 두지 않는다. 권한 개념이 없는 환경에서 쓴다. */
    static Entitlements unrestricted() {
        return (tenantId, feature) -> true;
    }
}
