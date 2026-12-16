package org.example.metrics;

import java.util.List;

public record ProjectMetrics(
        int classCount,
        int maxDepth,
        double averageDepth,
        double averageOverrides,
        double averageFields,
        AbcMetrics abc
) {
    public static ProjectMetrics summarize(List<ClassMetrics> classes, AbcMetrics abc) {
        var depths = classes.stream().mapToInt(ClassMetrics::depth).summaryStatistics();
        double overrides = classes.stream().mapToInt(ClassMetrics::overriddenMethods).average().orElse(0);
        double fields = classes.stream().mapToInt(ClassMetrics::fields).average().orElse(0);
        int maxDepth = classes.isEmpty() ? 0 : depths.getMax();
        return new ProjectMetrics(classes.size(), maxDepth, depths.getAverage(), overrides, fields, abc);
    }
}
