package io.github.hjjang.reportcomposer.model;

/**
 * 한 줄로 보여 주는 수치.
 *
 * @param note 값에 붙는 짧은 설명. 없으면 {@code null}
 *
 * @author hjjang
 */
public record Metric(String label, String value, String note) {

    public static Metric of(String label, String value) {
        return new Metric(label, value, null);
    }

    /** 값은 그대로 두고 말만 바꾼 사본. 값은 데이터이므로 용어 치환 대상이 아니다. */
    public Metric withWording(String label, String note) {
        return new Metric(label, value, note);
    }
}
