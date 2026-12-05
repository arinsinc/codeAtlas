package com.codeatlas.docs;

import java.util.Arrays;
import java.util.List;

/**
 * Classifies an indexed file as source code or one of several documentation kinds.
 * The {@code name()} value is stored as the {@code docType} chunk metadata label.
 */
public enum DocType {
    CODE,
    README,
    ADR,
    DESIGN,
    RUNBOOK,
    WIKI,
    GUIDE,
    API_DOC,
    CHANGELOG,
    TUTORIAL,
    REFERENCE;

    /** Returns the labels for all non-code documentation types. */
    public static List<String> docLabels() {
        return Arrays.stream(values())
                .filter(type -> type != CODE)
                .map(Enum::name)
                .toList();
    }

    /** Returns true when {@code label} is a known documentation type (not {@code CODE}). */
    public static boolean isDocLabel(String label) {
        if (label == null) {
            return false;
        }
        return Arrays.stream(values())
                .anyMatch(type -> type != CODE && type.name().equalsIgnoreCase(label));
    }
}
