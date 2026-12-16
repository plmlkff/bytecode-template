package org.example;

import org.example.analysis.JarAnalyzer;
import org.example.report.ReportWriter;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;

public final class Main {
    public static void main(String[] args) {
        try {
            if (args.length < 1 || args.length > 2 || !args[0].toLowerCase(Locale.ROOT).endsWith(".jar")) {
                throw new IllegalArgumentException("Использование: bytecode-template <архив.jar> [отчёт.json]");
            }
            Path input = Path.of(args[0]);
            Path output = Path.of(args.length == 2 ? args[1] : "report.json");
            if (!Files.isRegularFile(input)) {
                throw new IllegalArgumentException("JAR-файл не найден: " + input);
            }
            if (Files.exists(output) && Files.isSameFile(input, output)) {
                throw new IllegalArgumentException("Пути к JAR и отчёту должны различаться");
            }

            var report = new JarAnalyzer().analyze(input);
            var writer = new ReportWriter();
            writer.writeJson(report, output);
            writer.print(report);
            System.out.println("JSON-отчёт: " + output);
        } catch (IllegalArgumentException | IOException | SecurityException e) {
            System.err.println("Ошибка: " + e.getMessage());
            System.exit(1);
        }
    }
}
