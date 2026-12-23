package io.github.hjjang.reportcomposer.render;

import io.github.hjjang.reportcomposer.model.ReportDocument;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.io.UncheckedIOException;

/**
 * 리포트 한 부를 특정 형식으로 써 내보낸다.
 *
 * <p>형식을 더할 때 섹션이나 조립 쪽을 고치지 않는다. 이 자리를 하나 더 구현하면 된다.
 *
 * @author hjjang
 */
public interface ReportRenderer {

    String formatId();

    String fileExtension();

    void render(ReportDocument document, OutputStream out) throws IOException;

    default byte[] renderToBytes(ReportDocument document) {
        try (ByteArrayOutputStream buffer = new ByteArrayOutputStream()) {
            render(document, buffer);
            return buffer.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException("[composer] 리포트를 쓰지 못했습니다: " + formatId(), e);
        }
    }
}
