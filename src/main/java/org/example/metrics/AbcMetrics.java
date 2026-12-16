package org.example.metrics;

public record AbcMetrics(long assignments, long branches, long conditions, double value) {
    public AbcMetrics(long assignments, long branches, long conditions) {
        this(assignments, branches, conditions, Math.sqrt(
                (double) assignments * assignments
                        + (double) branches * branches
                        + (double) conditions * conditions));
    }
}
