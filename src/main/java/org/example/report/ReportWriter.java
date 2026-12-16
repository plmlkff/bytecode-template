package org.example.report;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import org.example.metrics.AbcMetrics;
import org.example.metrics.AnalysisReport;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;

public final class ReportWriter {
    private final Gson gson = new GsonBuilder().setPrettyPrinting().create();

    public void writeJson(AnalysisReport report, Path output) throws IOException {
        try {
            Path parent = output.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            Files.writeString(output, gson.toJson(report) + System.lineSeparator());
        } catch (IOException e) {
            throw new IOException("Не удалось записать отчёт " + output + ": " + e.getMessage(), e);
        }
    }

    public void print(AnalysisReport report) {
        System.out.println("Классы:");
        for (var type : report.classes()) {
            System.out.printf("%s: глубина %d, переопределений %d, полей %d, %s%n",
                    type.name(), type.depth(), type.overriddenMethods(), type.fields(), formatAbc(type.abc()));
        }
        if (!report.interfaces().isEmpty()) {
            System.out.println("Интерфейсы:");
            report.interfaces().forEach((name, abc) -> System.out.println(name + ": " + formatAbc(abc)));
        }

        var project = report.project();
        System.out.printf(Locale.ROOT, """

                Проект
                Классов: %d
                Максимальная глубина наследования: %d
                Средняя глубина наследования: %.4f
                Среднее число переопределённых методов: %.4f
                Среднее число полей: %.4f
                %s
                """, project.classCount(), project.maxDepth(), project.averageDepth(),
                project.averageOverrides(), project.averageFields(), formatAbc(project.abc()));
    }

    private String formatAbc(AbcMetrics abc) {
        return String.format(Locale.ROOT, "A=%d, B=%d, C=%d, ABC=%.4f",
                abc.assignments(), abc.branches(), abc.conditions(), abc.value());
    }
}
