package com.codeatlas.common;

/**
 * A user-supplied selector for a code artifact: a file path, a symbol
 * ({@code Class#method}), a natural-language flow description, or a combination.
 *
 * @param type        the kind of artifact ({@code FILE}, {@code CLASS}, {@code METHOD}, {@code FLOW})
 * @param path        workspace-relative file path (optional)
 * @param symbol      class/method symbol (optional)
 * @param description free-form description of the target (optional)
 */
public record CodeTarget(TargetType type, String path, String symbol, String description) {

    public CodeTarget {
        boolean empty = (path == null || path.isBlank())
                && (symbol == null || symbol.isBlank())
                && (description == null || description.isBlank());
        if (type == null && empty) {
            throw new IllegalArgumentException("target must specify a type or at least one of path, symbol, description");
        }
    }
}
