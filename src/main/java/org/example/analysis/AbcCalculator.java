package org.example.analysis;

import org.example.metrics.AbcMetrics;
import org.objectweb.asm.tree.ClassNode;

import static org.objectweb.asm.Opcodes.*;

final class AbcCalculator {
    private AbcCalculator() {}

    static AbcMetrics calculate(ClassNode type) {
        long assignments = 0;
        long branches = 0;
        long conditions = 0;
        for (var method : type.methods) {
            for (var instruction : method.instructions) {
                switch (instruction.getOpcode()) {
                    case ISTORE, LSTORE, FSTORE, DSTORE, ASTORE -> assignments++;
                    case INVOKEVIRTUAL, INVOKESTATIC, INVOKESPECIAL, INVOKEINTERFACE, INVOKEDYNAMIC -> branches++;
                    case IFEQ, IFNE, IFLT, IFGE, IFGT, IFLE,
                         IF_ICMPEQ, IF_ICMPNE, IF_ICMPLT, IF_ICMPGE, IF_ICMPGT, IF_ICMPLE,
                         IF_ACMPEQ, IF_ACMPNE, IFNULL, IFNONNULL, TABLESWITCH, LOOKUPSWITCH -> conditions++;
                }
            }
        }
        return new AbcMetrics(assignments, branches, conditions);
    }
}
