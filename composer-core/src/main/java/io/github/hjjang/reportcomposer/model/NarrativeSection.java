package io.github.hjjang.reportcomposer.model;

import java.util.List;

/**
 * 문단으로 이루어진 섹션.
 *
 * @author hjjang
 */
public record NarrativeSection(String id, String heading, List<String> paragraphs) implements Section {

    public NarrativeSection {
        paragraphs = List.copyOf(paragraphs);
    }

    @Override
    public Section withHeading(String heading) {
        return new NarrativeSection(id, heading, paragraphs);
    }

    public NarrativeSection withParagraphs(List<String> paragraphs) {
        return new NarrativeSection(id, heading, paragraphs);
    }
}
