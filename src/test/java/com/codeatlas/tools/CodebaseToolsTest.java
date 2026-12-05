package com.codeatlas.tools;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.codeatlas.config.CodeAtlasProperties;
import com.codeatlas.ingest.RepositoryCrawler;

class CodebaseToolsTest {

    @TempDir
    Path root;

    private CodebaseTools tools;

    @BeforeEach
    void setUp() {
        CodeAtlasProperties properties = new CodeAtlasProperties();
        properties.getWorkspace().setRoot(root.toString());

        WorkspaceFiles workspaceFiles = new WorkspaceFiles(properties);
        RepositoryCrawler crawler = new RepositoryCrawler(Set.of(".git", "target", "build"), 1_048_576L);
        tools = new CodebaseTools(workspaceFiles, crawler);
    }

    @Test
    void readsWholeFileWithLineNumbers() throws Exception {
        write("src/main/java/A.java", "package a;\nclass A {\n  int x = 1;\n}\n");

        String result = tools.readFile("src/main/java/A.java", null, null);

        assertThat(result).contains("File: src/main/java/A.java");
        assertThat(result).contains("1: package a;");
        assertThat(result).contains("4: }");
    }

    @Test
    void readsRequestedLineRange() throws Exception {
        write("B.java", "one\ntwo\nthree\nfour\n");

        String result = tools.readFile("B.java", 2, 3);

        assertThat(result).contains("lines 2-3 of 4");
        assertThat(result).contains("2: two");
        assertThat(result).contains("3: three");
        assertThat(result).doesNotContain("1: one");
    }

    @Test
    void readFileReportsMissingFile() {
        assertThat(tools.readFile("nope.txt", null, null)).contains("File not found");
    }

    @Test
    void readFileRejectsPathEscapingRoot() {
        assertThat(tools.readFile("../outside.txt", null, null)).contains("escapes the workspace root");
    }

    @Test
    void listDirectoryListsEntries() throws Exception {
        write("dir/one.txt", "1");
        write("dir/two.txt", "2");

        String result = tools.listDirectory("dir");

        assertThat(result).contains("file one.txt");
        assertThat(result).contains("file two.txt");
    }

    @Test
    void searchCodeFindsMatchingFilesAndLines() throws Exception {
        write("src/A.java", "class A {\n  void applyDiscount() {}\n}\n");
        write("src/B.java", "class B {}\n");

        String result = tools.searchCode("applyDiscount");

        assertThat(result).contains("src/A.java:2:");
        assertThat(result).doesNotContain("src/B.java");
    }

    @Test
    void searchCodeReportsNoMatches() throws Exception {
        write("src/A.java", "class A {}\n");

        assertThat(tools.searchCode("doesNotExist")).contains("No matches found");
    }

    private void write(String relative, String content) throws Exception {
        Path target = root.resolve(relative);
        Files.createDirectories(target.getParent());
        Files.writeString(target, content, StandardCharsets.UTF_8);
    }
}
