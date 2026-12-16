package org.example.metrics;

public record ClassMetrics(String name, int depth, int overriddenMethods, int fields, AbcMetrics abc) {}
