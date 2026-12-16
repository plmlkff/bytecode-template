package org.example.analysis;

import org.example.metrics.AbcMetrics;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.objectweb.asm.Opcodes.*;

record ClassInfo(
        String name,
        String superName,
        List<String> interfaces,
        boolean isInterface,
        int fields,
        Map<String, Integer> methods,
        Map<String, String> bridgeTargets,
        AbcMetrics abc
) {
    private static final int EXCLUDED = ACC_STATIC | ACC_PRIVATE | ACC_SYNTHETIC;

    static ClassInfo from(ClassNode node) {
        Map<String, Integer> methods = new HashMap<>();
        Map<String, String> bridgeTargets = new HashMap<>();
        for (var method : node.methods) {
            if ((method.access & ACC_BRIDGE) != 0) {
                registerBridge(node.name, method, bridgeTargets);
            } else if ((method.access & EXCLUDED) == 0 && !method.name.startsWith("<")) {
                methods.put(signature(method.name, method.desc), method.access);
            }
        }
        return new ClassInfo(node.name, node.superName, node.interfaces, (node.access & ACC_INTERFACE) != 0,
                node.fields.size(), methods, bridgeTargets, AbcCalculator.calculate(node));
    }

    private static void registerBridge(String owner, MethodNode method, Map<String, String> targets) {
        for (var instruction : method.instructions) {
            if (instruction instanceof MethodInsnNode call
                    && call.owner.equals(owner) && call.name.equals(method.name)) {
                targets.put(signature(method.name, method.desc), signature(call.name, call.desc));
                return;
            }
        }
    }

    private static String signature(String name, String descriptor) {
        return name + descriptor.substring(0, descriptor.indexOf(')') + 1);
    }

    String packageName() {
        return name.substring(0, name.lastIndexOf('/') + 1);
    }
}
