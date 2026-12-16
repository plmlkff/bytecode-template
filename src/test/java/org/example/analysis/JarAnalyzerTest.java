package org.example.analysis;

import org.example.metrics.AnalysisReport;
import org.example.metrics.ClassMetrics;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;
import java.util.jar.JarEntry;
import java.util.jar.JarOutputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;

class JarAnalyzerTest {
    private final JarAnalyzer analyzer = new JarAnalyzer();

    @TempDir
    Path directory;

    @Test
    void aggregatesSampleMetricsWithoutIncludingInterfacesInAverages() throws IOException {
        var project = analyzer.analyze(Path.of("src/main/resources/sample.jar")).project();

        assertEquals(8, project.classCount());
        assertEquals(1, project.maxDepth());
        assertEquals(5.0 / 8, project.averageDepth());
        assertEquals(6.0 / 8, project.averageOverrides());
        assertEquals(7.0 / 8, project.averageFields());
        assertEquals(6, project.abc().assignments());
        assertEquals(35, project.abc().branches());
        assertEquals(7, project.abc().conditions());
        assertEquals(Math.sqrt(6 * 6 + 35 * 35 + 7 * 7), project.abc().value(), 1e-9);
    }

    @Test
    void countsInheritedContractsButSkipsOverloadsAndHiddenMethods() throws IOException {
        var report = analyze(Leaf.class, Middle.class, Base.class, Named.class);
        var leaf = metricsFor(report, Leaf.class);

        assertEquals(2, leaf.depth());
        assertEquals(2, leaf.overriddenMethods());
        assertEquals(2, report.project().maxDepth());
        assertEquals(1.0, report.project().averageDepth());
        assertEquals(2.0 / 3, report.project().averageOverrides());
    }

    @Test
    void stopsAtMissingParent() throws IOException {
        var report = analyze(Leaf.class, Middle.class);

        assertEquals(0, metricsFor(report, Middle.class).depth());
        assertEquals(1, metricsFor(report, Leaf.class).depth());
        assertEquals(0, metricsFor(report, Leaf.class).overriddenMethods());
    }

    @Test
    void countsDeclaredFieldsIncludingGeneratedEnumFields() throws IOException {
        var report = analyze(State.class, Point.class);

        assertEquals(3, metricsFor(report, State.class).fields());
        assertEquals(2, metricsFor(report, Point.class).fields());
        assertEquals(2.5, report.project().averageFields());
    }

    @Test
    void countsBothSwitchesAndInitializerCallsButIgnoresIncrements() throws IOException {
        var abc = analyze(Branches.class).classes().getFirst().abc();

        assertEquals(1, abc.assignments());
        assertEquals(2, abc.branches());
        assertEquals(2, abc.conditions());
        assertEquals(3.0, abc.value(), 1e-9);
    }

    private AnalysisReport analyze(Class<?>... types) throws IOException {
        Path path = directory.resolve("classes.jar");
        try (var jar = new JarOutputStream(Files.newOutputStream(path))) {
            for (var type : types) {
                String entry = type.getName().replace('.', '/') + ".class";
                jar.putNextEntry(new JarEntry(entry));
                try (var input = Objects.requireNonNull(type.getResourceAsStream("/" + entry), entry)) {
                    input.transferTo(jar);
                }
                jar.closeEntry();
            }
        }
        return analyzer.analyze(path);
    }

    private ClassMetrics metricsFor(AnalysisReport report, Class<?> type) {
        return report.classes().stream()
                .filter(metrics -> metrics.name().equals(type.getName()))
                .findFirst()
                .orElseThrow();
    }

    interface Named<T> {
        String name(T value);
    }

    abstract static class Base implements Named<String> {
        abstract void publish();
        private void reset() {}
        static void clear() {}
    }

    abstract static class Middle extends Base {}

    static class Leaf extends Middle {
        @Override
        public String name(String value) {
            return value;
        }

        @Override
        void publish() {}

        void publish(int value) {}
        void reset() {}
        static void clear() {}
    }

    enum State { READY, DONE }

    record Point(int x, int y) {}

    static class Branches {
        static final int INITIAL = Integer.parseInt("1");

        int adjust(int input) {
            int result = input;
            switch (input) {
                case 1, 2, 3, 4 -> result++;
                default -> result--;
            }
            return switch (result) {
                case 0, 1000 -> INITIAL;
                default -> result;
            };
        }
    }
}
