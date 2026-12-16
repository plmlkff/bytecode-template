package org.example.analysis;

import org.example.metrics.ClassMetrics;

import java.io.IOException;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import static org.objectweb.asm.Opcodes.ACC_PROTECTED;
import static org.objectweb.asm.Opcodes.ACC_PUBLIC;

final class ClassHierarchy {
    private final Map<String, ClassInfo> types;

    ClassHierarchy(Map<String, ClassInfo> types) {
        this.types = types;
    }

    ClassMetrics measure(ClassInfo type) throws IOException {
        int depth = 0;
        Set<String> overridden = new HashSet<>();
        Set<String> visited = new HashSet<>();
        var pending = new ArrayDeque<String>();
        pending.add(type.name());

        while (!pending.isEmpty()) {
            String name = pending.remove();
            ClassInfo current = types.get(name);
            if (current == null || !visited.add(name)) {
                continue;
            }
            if (current != type) {
                collectOverrides(type, current, overridden);
            }
            if (!current.isInterface() && current.superName() != null && types.containsKey(current.superName())) {
                if (visited.contains(current.superName())) {
                    throw new IOException("Цикл наследования у " + current.name());
                }
                depth++;
                pending.add(current.superName());
            }
            pending.addAll(current.interfaces());
        }
        return new ClassMetrics(type.name().replace('/', '.'), depth, overridden.size(), type.fields(), type.abc());
    }

    private void collectOverrides(ClassInfo type, ClassInfo parent, Set<String> overridden) {
        boolean samePackage = type.packageName().equals(parent.packageName());
        parent.methods().forEach((signature, access) -> {
            String target = type.bridgeTargets().getOrDefault(signature, signature);
            boolean visible = samePackage || (access & (ACC_PUBLIC | ACC_PROTECTED)) != 0;
            if (visible && type.methods().containsKey(target)) {
                overridden.add(target);
            }
        });
    }
}
