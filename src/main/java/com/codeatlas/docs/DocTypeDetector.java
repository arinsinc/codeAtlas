package com.codeatlas.docs;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import org.springframework.stereotype.Component;

/**
 * Heuristically classifies a repository-relative file path as source code or a
 * documentation type, returning a {@link DocType} label for chunk metadata.
 */
@Component
public class DocTypeDetector {

    private static final Set<String> DOC_EXTENSIONS = Set.of(
            "md", "markdown", "rst", "adoc", "asciidoc", "txt", "textile", "org");

    private static final Set<String> DOC_DIR_MARKERS = Set.of("docs", "doc", "documentation");

    public String detect(String relativePath) {
        if (relativePath == null || relativePath.isBlank()) {
            return DocType.CODE.name();
        }

        String normalized = relativePath.replace('\\', '/').toLowerCase(Locale.ROOT);
        String fileName = normalized.substring(normalized.lastIndexOf('/') + 1);

        boolean underDocDir = Arrays.stream(normalized.split("/"))
                .anyMatch(DOC_DIR_MARKERS::contains);
        boolean docExtension = DOC_EXTENSIONS.contains(extension(fileName));
        boolean wellKnownDoc = isWellKnownDoc(fileName);

        if (!underDocDir && !docExtension && !wellKnownDoc) {
            return DocType.CODE.name();
        }
        return classify(normalized).name();
    }

    private boolean isWellKnownDoc(String fileName) {
        String base = stripExtension(fileName);
        return base.startsWith("readme")
                || base.contains("changelog")
                || base.contains("contributing")
                || base.contains("getting-started")
                || base.contains("quickstart")
                || base.contains("quick-start")
                || base.contains("development")
                || base.contains("tutorial")
                || base.contains("how-to")
                || base.contains("howto")
                || base.contains("walkthrough")
                || base.contains("guide")
                || base.contains("faq")
                || base.contains("api")
                || base.contains("endpoint")
                || base.contains("openapi")
                || base.contains("swagger")
                || base.contains("adr")
                || base.contains("decision")
                || base.contains("runbook")
                || base.contains("wiki")
                || base.equals("license")
                || base.equals("notice")
                || base.equals("security")
                || base.equals("architecture")
                || base.equals("design")
                || base.equals("code-of-conduct");
    }

    private DocType classify(String normalizedPath) {
        String fileName = normalizedPath.substring(normalizedPath.lastIndexOf('/') + 1);
        String base = stripExtension(fileName);
        List<String> segments = Arrays.asList(normalizedPath.split("/"));

        if (base.startsWith("readme")) {
            return DocType.README;
        }
        if (segments.contains("adr") || segments.contains("adrs")
                || base.contains("adr") || base.contains("decision-record")
                || base.contains("decision")) {
            return DocType.ADR;
        }
        if (segments.contains("runbook") || segments.contains("runbooks")
                || base.contains("runbook") || base.contains("operations")
                || base.contains("incident")) {
            return DocType.RUNBOOK;
        }
        if (segments.contains("wiki")) {
            return DocType.WIKI;
        }
        if (base.contains("design") || base.contains("architecture") || base.contains("blueprint")) {
            return DocType.DESIGN;
        }
        if (base.contains("changelog") || base.contains("changes") || base.contains("history")) {
            return DocType.CHANGELOG;
        }
        if (base.contains("contributing") || base.contains("getting-started")
                || base.contains("quickstart") || base.contains("quick-start")
                || base.contains("development") || base.contains("guide") || base.contains("faq")) {
            return DocType.GUIDE;
        }
        if (base.contains("tutorial") || base.contains("how-to") || base.contains("howto")
                || base.contains("walkthrough")) {
            return DocType.TUTORIAL;
        }
        if (base.contains("api") || base.contains("endpoint") || base.contains("openapi")
                || base.contains("swagger")) {
            return DocType.API_DOC;
        }
        return DocType.REFERENCE;
    }

    private String extension(String fileName) {
        int dot = fileName.lastIndexOf('.');
        if (dot < 0 || dot == fileName.length() - 1) {
            return "";
        }
        return fileName.substring(dot + 1);
    }

    private String stripExtension(String fileName) {
        int dot = fileName.lastIndexOf('.');
        return dot < 0 ? fileName : fileName.substring(0, dot);
    }
}
