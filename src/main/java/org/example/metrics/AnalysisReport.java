package org.example.metrics;

import java.util.List;
import java.util.Map;

public record AnalysisReport(
        ProjectMetrics project,
        List<ClassMetrics> classes,
        Map<String, AbcMetrics> interfaces
) {}
