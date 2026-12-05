package com.codeatlas.ingest;

import java.util.Map;

/**
 * Maps a file extension to a human-readable language label for chunk metadata.
 */
public final class LanguageDetector {

    private static final Map<String, String> EXTENSIONS = Map.ofEntries(
            Map.entry("java", "java"),
            Map.entry("kt", "kotlin"),
            Map.entry("scala", "scala"),
            Map.entry("groovy", "groovy"),
            Map.entry("js", "javascript"),
            Map.entry("jsx", "javascript"),
            Map.entry("mjs", "javascript"),
            Map.entry("cjs", "javascript"),
            Map.entry("ts", "typescript"),
            Map.entry("tsx", "typescript"),
            Map.entry("py", "python"),
            Map.entry("go", "go"),
            Map.entry("rs", "rust"),
            Map.entry("c", "c"),
            Map.entry("h", "c"),
            Map.entry("cpp", "cpp"),
            Map.entry("cc", "cpp"),
            Map.entry("cxx", "cpp"),
            Map.entry("hpp", "cpp"),
            Map.entry("cs", "csharp"),
            Map.entry("rb", "ruby"),
            Map.entry("php", "php"),
            Map.entry("swift", "swift"),
            Map.entry("sh", "shell"),
            Map.entry("bash", "shell"),
            Map.entry("zsh", "shell"),
            Map.entry("sql", "sql"),
            Map.entry("html", "html"),
            Map.entry("htm", "html"),
            Map.entry("css", "css"),
            Map.entry("scss", "scss"),
            Map.entry("less", "less"),
            Map.entry("json", "json"),
            Map.entry("yaml", "yaml"),
            Map.entry("yml", "yaml"),
            Map.entry("xml", "xml"),
            Map.entry("md", "markdown"),
            Map.entry("markdown", "markdown"),
            Map.entry("rst", "restructuredtext"),
            Map.entry("txt", "text"),
            Map.entry("toml", "toml"),
            Map.entry("gradle", "gradle"),
            Map.entry("properties", "properties"),
            Map.entry("dockerfile", "dockerfile"),
            Map.entry("tf", "terraform"),
            Map.entry("proto", "protobuf"));

    private LanguageDetector() {
    }

    public static String detect(String fileName) {
        String lower = fileName.toLowerCase();
        int dot = lower.lastIndexOf('.');
        if (dot < 0 || dot == lower.length() - 1) {
            return detectSpecial(lower);
        }
        String ext = lower.substring(dot + 1);
        return EXTENSIONS.getOrDefault(ext, detectSpecial(lower));
    }

    private static String detectSpecial(String lowerName) {
        if (lowerName.equals("dockerfile")) {
            return "dockerfile";
        }
        if (lowerName.startsWith("dockerfile.")) {
            return "dockerfile";
        }
        if (lowerName.equals("makefile")) {
            return "makefile";
        }
        if (lowerName.equals("license") || lowerName.equals("license.md")) {
            return "text";
        }
        return "text";
    }
}
