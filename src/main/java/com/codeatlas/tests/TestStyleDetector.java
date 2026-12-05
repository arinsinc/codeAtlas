package com.codeatlas.tests;

import java.io.IOException;
import java.util.List;
import java.util.Locale;

import org.springframework.stereotype.Component;

import com.codeatlas.ingest.RepositoryCrawler;
import com.codeatlas.ingest.RepositoryCrawler.SourceFile;
import com.codeatlas.tools.WorkspaceFiles;

/**
 * Detects the project's test framework and mocking style by scanning existing test
 * files in the workspace. Falls back to a sensible default when no tests are found.
 */
@Component
public class TestStyleDetector {

    private static final String DEFAULT_STYLE = "JUnit 5 + Mockito";

    private final WorkspaceFiles workspaceFiles;

    private final RepositoryCrawler crawler;

    public TestStyleDetector(WorkspaceFiles workspaceFiles, RepositoryCrawler crawler) {
        this.workspaceFiles = workspaceFiles;
        this.crawler = crawler;
    }

    public String detect() {
        try {
            List<SourceFile> tests = crawler.crawl(workspaceFiles.root()).stream()
                    .filter(file -> looksLikeTest(file.relativePath()))
                    .toList();

            if (tests.isEmpty()) {
                return DEFAULT_STYLE;
            }

            String all = tests.stream()
                    .map(SourceFile::content)
                    .reduce("", (a, b) -> a + '\n' + b)
                    .toLowerCase(Locale.ROOT);

            String framework = resolveFramework(all);
            boolean mockito = all.contains("org.mockito");
            return mockito ? framework + " + Mockito" : framework;
        }
        catch (IOException ex) {
            return DEFAULT_STYLE;
        }
    }

    private boolean looksLikeTest(String relativePath) {
        String lower = relativePath.toLowerCase(Locale.ROOT);
        boolean inTestTree = lower.contains("/test/") || lower.contains("src/test");
        String fileName = lower.substring(lower.lastIndexOf('/') + 1);
        boolean testName = fileName.contains("test") || fileName.contains("spec") || fileName.contains("tests");
        return inTestTree || testName;
    }

    private String resolveFramework(String content) {
        if (content.contains("spock.lang")) {
            return "Spock";
        }
        if (content.contains("org.testng")) {
            return "TestNG";
        }
        if (content.contains("org.junit.jupiter")) {
            return "JUnit 5";
        }
        if (content.contains("org.junit.") || content.contains("org.junit")) {
            return "JUnit 4";
        }
        return "JUnit 5";
    }
}
