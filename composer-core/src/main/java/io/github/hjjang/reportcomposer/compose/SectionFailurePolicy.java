package io.github.hjjang.reportcomposer.compose;

/**
 * 섹션 하나가 조립 도중 터졌을 때 무엇을 할지.
 *
 * <p>정답이 하나가 아니라 호출자가 정한다.
 * 완결성이 중요한 리포트라면 한 섹션이 비느니 전체를 실패시키는 쪽이 낫고,
 * 대량 발행이라면 한 건 때문에 나머지가 멈추지 않는 쪽이 낫다.
 *
 * <p>기본값은 {@link #FAIL_FAST}다. 문서가 만들어지긴 하는데 섹션 하나가 조용히 비어 있는 것이
 * 가장 나쁜 실패이므로, 격리는 그 위험을 알고 고르는 선택이어야 한다.
 *
 * @author hjjang
 */
public enum SectionFailurePolicy {

    /** 터진 섹션의 원인을 달아 조립 전체를 실패시킨다. */
    FAIL_FAST,

    /**
     * 터진 섹션만 빼고 나머지를 낸다. 사유는 기록에 남고 {@code Composition.complete()}가 거짓이 된다.
     *
     * <p>격리만 해 두고 기록을 보지 않으면, 섹션이 빠진 리포트가 그대로 나간다.
     * 발행 전에 {@code complete()}를 확인하는 것이 이 선택의 전제다.
     */
    ISOLATE
}
