package com.codeatlas.tests;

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
import com.codeatlas.tools.WorkspaceFiles;

class TestStyleDetectorTest {

    @TempDir
    Path root;

    private TestStyleDetector detector;

    @BeforeEach
    void setUp() {
        CodeAtlasProperties properties = new CodeAtlasProperties();
        properties.getWorkspace().setRoot(root.toString());

        WorkspaceFiles workspaceFiles = new WorkspaceFiles(properties);
        RepositoryCrawler crawler = new RepositoryCrawler(Set.of(".git", "target", "build"), 1_048_576L);
        detector = new TestStyleDetector(workspaceFiles, crawler);
    }

    @Test
    void defaultsWhenNoTestsExist() {
        assertThat(detector.detect()).isEqualTo("JUnit 5 + Mockito");
    }

    @Test
    void detectsJunit5AndMockito() throws Exception {
        write("src/test/java/com/example/FooTest.java",
                "import org.junit.jupiter.api.Test;\nimport org.mockito.Mock;\nclass FooTest {}");

        assertThat(detector.detect()).isEqualTo("JUnit 5 + Mockito");
    }

    @Test
    void detectsSpock() throws Exception {
        write("src/test/groovy/com/example/FooSpec.groovy",
                "import spock.lang.Specification\nclass FooSpec extends Specification {}");

        assertThat(detector.detect()).isEqualTo("Spock");
    }

    @Test
    void detectsTestNg() throws Exception {
        write("src/test/java/com/example/FooTest.java",
                "import org.testng.annotations.Test;\nclass FooTest {}");

        assertThat(detector.detect()).isEqualTo("TestNG");
    }

    private void write(String relative, String content) throws Exception {
        Path target = root.resolve(relative);
        Files.createDirectories(target.getParent());
        Files.writeString(target, content, StandardCharsets.UTF_8);
    }
}
