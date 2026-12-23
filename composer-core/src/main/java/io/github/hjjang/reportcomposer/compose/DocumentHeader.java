package io.github.hjjang.reportcomposer.compose;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 표지에 올라가는 정보.
 *
 * @author hjjang
 */
public record DocumentHeader(String title, String subtitle, Map<String, String> meta) {

    public DocumentHeader {
        meta = new LinkedHashMap<>(meta);
    }

    public static DocumentHeader of(String title, String subtitle) {
        return new DocumentHeader(title, subtitle, Map.of());
    }
}
