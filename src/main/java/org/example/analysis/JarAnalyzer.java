package org.example.analysis;

import org.example.metrics.AbcMetrics;
import org.example.metrics.AnalysisReport;
import org.example.metrics.ClassMetrics;
import org.example.metrics.ProjectMetrics;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.ClassNode;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.TreeMap;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import java.util.zip.ZipException;

public final class JarAnalyzer {
    public AnalysisReport analyze(Path path) throws IOException {
        Map<String, ClassInfo> types = readClasses(path);
        var hierarchy = new ClassHierarchy(types);
        var classes = new ArrayList<ClassMetrics>();
        var interfaces = new LinkedHashMap<String, AbcMetrics>();
        long assignments = 0;
        long branches = 0;
        long conditions = 0;

        for (var type : types.values()) {
            if (type.isInterface()) {
                interfaces.put(type.name().replace('/', '.'), type.abc());
            } else {
                classes.add(hierarchy.measure(type));
            }
            assignments += type.abc().assignments();
            branches += type.abc().branches();
            conditions += type.abc().conditions();
        }

        var project = ProjectMetrics.summarize(classes, new AbcMetrics(assignments, branches, conditions));
        return new AnalysisReport(project, classes, interfaces);
    }

    private Map<String, ClassInfo> readClasses(Path path) throws IOException {
        Map<String, ClassInfo> types = new TreeMap<>();
        try (var jar = new JarFile(path.toFile())) {
            var entries = jar.entries();
            while (entries.hasMoreElements()) {
                JarEntry entry = entries.nextElement();
                if (isClassFile(entry.getName())) {
                    ClassInfo type = readClass(jar, entry);
                    types.put(type.name(), type);
                }
            }
        } catch (ZipException e) {
            throw new IOException("Не удалось прочитать JAR " + path + ": " + e.getMessage(), e);
        }
        return types;
    }

    private boolean isClassFile(String path) {
        String file = path.substring(path.lastIndexOf('/') + 1);
        return file.endsWith(".class") && !path.startsWith("META-INF/versions/")
                && !file.equals("module-info.class") && !file.equals("package-info.class");
    }

    private ClassInfo readClass(JarFile jar, JarEntry entry) throws IOException {
        try (var input = jar.getInputStream(entry)) {
            var reader = new ClassReader(input);
            if (reader.readInt(0) != 0xCAFEBABE) {
                throw new IOException("Неверный заголовок " + entry.getName());
            }
            var node = new ClassNode();
            reader.accept(node, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
            return ClassInfo.from(node);
        } catch (RuntimeException e) {
            throw new IOException("Ошибка разбора " + entry.getName() + ": " + e.getMessage(), e);
        }
    }
}
