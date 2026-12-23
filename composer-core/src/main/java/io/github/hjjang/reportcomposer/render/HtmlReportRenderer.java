package io.github.hjjang.reportcomposer.render;

import io.github.hjjang.reportcomposer.model.MetricSection;
import io.github.hjjang.reportcomposer.model.Metric;
import io.github.hjjang.reportcomposer.model.NarrativeSection;
import io.github.hjjang.reportcomposer.model.ReportDocument;
import io.github.hjjang.reportcomposer.model.Section;
import io.github.hjjang.reportcomposer.model.TableSection;

import java.io.IOException;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.util.Map;

/**
 * 섹션을 HTML로 옮긴다. 화면용과 인쇄용이 이 마크업을 공유하고 스타일만 달리 쓴다.
 *
 * <p>마크업까지 따로 두면 같은 섹션이 두 곳에서 각자 바뀌어 두 형식의 내용이 어긋난다.
 *
 * @author hjjang
 */
public abstract class HtmlReportRenderer implements ReportRenderer {

    @Override
    public String fileExtension() {
        return "html";
    }

    /** 이 형식이 쓸 스타일. */
    protected abstract String stylesheet();

    @Override
    public void render(ReportDocument document, OutputStream out) throws IOException {
        Writer writer = new OutputStreamWriter(out, StandardCharsets.UTF_8);
        writer.write("<!doctype html>\n<html lang=\"ko\">\n<head>\n");
        writer.write("<meta charset=\"utf-8\">\n");
        writer.write("<meta name=\"viewport\" content=\"width=device-width, initial-scale=1\">\n");
        writer.write("<title>" + escape(document.title()) + "</title>\n");
        writer.write("<style>\n" + stylesheet() + "</style>\n</head>\n<body>\n");
        writeHeader(writer, document);
        for (Section section : document.sections()) {
            writeSection(writer, section);
        }
        writer.write("</body>\n</html>\n");
        writer.flush();
    }

    private void writeHeader(Writer writer, ReportDocument document) throws IOException {
        writer.write("<header class=\"cover\">\n");
        writer.write("<h1>" + escape(document.title()) + "</h1>\n");
        if (document.subtitle() != null && !document.subtitle().isEmpty()) {
            writer.write("<p class=\"subtitle\">" + escape(document.subtitle()) + "</p>\n");
        }
        if (!document.meta().isEmpty()) {
            writer.write("<dl class=\"meta\">\n");
            for (Map.Entry<String, String> entry : document.meta().entrySet()) {
                writer.write("<dt>" + escape(entry.getKey()) + "</dt>");
                writer.write("<dd>" + escape(entry.getValue()) + "</dd>\n");
            }
            writer.write("</dl>\n");
        }
        writer.write("</header>\n");
    }

    private void writeSection(Writer writer, Section section) throws IOException {
        writer.write("<section id=\"" + escape(section.id()) + "\">\n");
        writer.write("<h2>" + escape(section.heading()) + "</h2>\n");
        switch (section) {
            case NarrativeSection narrative -> {
                for (String paragraph : narrative.paragraphs()) {
                    writer.write("<p>" + escape(paragraph) + "</p>\n");
                }
            }
            case TableSection table -> {
                writer.write("<table>\n<thead><tr>");
                for (String column : table.columns()) {
                    writer.write("<th>" + escape(column) + "</th>");
                }
                writer.write("</tr></thead>\n<tbody>\n");
                for (var row : table.rows()) {
                    writer.write("<tr>");
                    for (String cell : row) {
                        writer.write("<td>" + escape(cell) + "</td>");
                    }
                    writer.write("</tr>\n");
                }
                writer.write("</tbody>\n</table>\n");
            }
            case MetricSection metrics -> {
                writer.write("<ul class=\"metrics\">\n");
                for (Metric metric : metrics.metrics()) {
                    writer.write("<li><span class=\"label\">" + escape(metric.label()) + "</span>");
                    writer.write("<span class=\"value\">" + escape(metric.value()) + "</span>");
                    if (metric.note() != null && !metric.note().isEmpty()) {
                        writer.write("<span class=\"note\">" + escape(metric.note()) + "</span>");
                    }
                    writer.write("</li>\n");
                }
                writer.write("</ul>\n");
            }
        }
        writer.write("</section>\n");
    }

    protected static String escape(String text) {
        if (text == null) {
            return "";
        }
        return text.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;");
    }
}
