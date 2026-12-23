package io.github.hjjang.reportcomposer.compose;

/**
 * 섹션 하나가 들어갔는지, 빠졌다면 왜 빠졌는지.
 *
 * <p>"이 테넌트 리포트에 왜 이 섹션이 없나"는 운영에서 가장 자주 오는 질문이다.
 * 조립할 때 사유를 남겨 두면 설정을 뒤져 가며 추측하지 않아도 된다.
 *
 * @author hjjang
 */
public record CompositionNote(String sectionId, boolean included, String reason) {

    public static CompositionNote included(String sectionId) {
        return new CompositionNote(sectionId, true, "구성에 포함됨");
    }

    public static CompositionNote omitted(String sectionId, String reason) {
        return new CompositionNote(sectionId, false, reason);
    }
}
