package io.github.hjjang.reportcomposer.compose;

/**
 * 섹션 하나가 들어갔는지, 빠졌다면 왜 빠졌는지.
 *
 * <p>"이 테넌트 리포트에 왜 이 섹션이 없나"는 운영에서 가장 자주 오는 질문이다.
 * 조립할 때 사유를 남겨 두면 설정을 뒤져 가며 추측하지 않아도 된다.
 *
 * <p>규칙대로 빠진 것과 터져서 빠진 것을 구분한다.
 * 앞은 설계대로 동작한 결과이고 뒤는 사고다. 같은 자리에 섞어 두면 사고가 묻힌다.
 *
 * @author hjjang
 */
public record CompositionNote(String sectionId, Outcome outcome, String reason) {

    /**
     * @author hjjang
     */
    public enum Outcome {

        /** 리포트에 들어갔다. */
        INCLUDED,

        /** 규칙대로 빠졌다. 권한이 없거나 담을 내용이 없는 경우다. */
        OMITTED,

        /** 조립 도중 터져서 빠졌다. */
        FAILED
    }

    public static CompositionNote included(String sectionId) {
        return new CompositionNote(sectionId, Outcome.INCLUDED, "구성에 포함됨");
    }

    public static CompositionNote omitted(String sectionId, String reason) {
        return new CompositionNote(sectionId, Outcome.OMITTED, reason);
    }

    public static CompositionNote failed(String sectionId, String reason) {
        return new CompositionNote(sectionId, Outcome.FAILED, reason);
    }

    public boolean included() {
        return outcome == Outcome.INCLUDED;
    }

    /** 규칙이 아니라 사고로 빠졌는지. */
    public boolean failed() {
        return outcome == Outcome.FAILED;
    }
}
