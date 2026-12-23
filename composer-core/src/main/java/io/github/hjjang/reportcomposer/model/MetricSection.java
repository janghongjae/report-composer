package io.github.hjjang.reportcomposer.model;

import java.util.List;

/**
 * 수치를 나란히 보여 주는 섹션.
 *
 * @author hjjang
 */
public record MetricSection(String id, String heading, List<Metric> metrics) implements Section {

    public MetricSection {
        metrics = List.copyOf(metrics);
    }

    @Override
    public Section withHeading(String heading) {
        return new MetricSection(id, heading, metrics);
    }

    public MetricSection withMetrics(List<Metric> metrics) {
        return new MetricSection(id, heading, metrics);
    }
}
