package com.codeatlas.ingest;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class RepositoryCrawlerTest {

    @TempDir
    Path root;

    @Test
    void skipsExcludedAndBinaryFilesAndReturnsSortedSources() throws IOException {
        Files.createDirectories(root.resolve("src"));
        Files.createDirectories(root.resolve(".git"));
        Files.createDirectories(root.resolve("build"));
        Files.createDirectories(root.resolve("assets"));

        write("src/Main.java", "public class Main {}");
        write("src/Helper.java", "class Helper {}");
        write("README.md", "# README");
        write(".git/config", "[core]");
        write(".hidden.txt", "secret");
        write("build/out.class", "binary-ish");
        write("assets/image.png", "not really a png");
        write("large.txt", "x".repeat(10_000));

        byte[] binary = new byte[] { 'a', 0, 'b', 0, 'c' };
        Files.write(root.resolve("blob.dat"), binary);

        RepositoryCrawler crawler = new RepositoryCrawler(
                Set.of(".git", ".idea", "build", "target", "node_modules"), 1024);

        List<RepositoryCrawler.SourceFile> files = crawler.crawl(root);

        assertThat(files.stream().map(RepositoryCrawler.SourceFile::relativePath))
                .containsExactly("README.md", "src/Helper.java", "src/Main.java");
        assertThat(files).allSatisfy(file -> {
            if (file.relativePath().endsWith(".java")) {
                assertThat(file.language()).isEqualTo("java");
            }
            if (file.relativePath().equals("README.md")) {
                assertThat(file.language()).isEqualTo("markdown");
            }
        });
    }

    @Test
    void rejectsNonExistentRoot() {
        RepositoryCrawler crawler = new RepositoryCrawler(Set.of(), 1024);
        assertThat(org.assertj.core.api.Assertions.catchThrowable(() -> crawler.crawl(root.resolve("nope"))))
                .isInstanceOf(IllegalArgumentException.class);
    }

    private void write(String relative, String content) throws IOException {
        Path target = root.resolve(relative);
        Files.createDirectories(target.getParent());
        Files.writeString(target, content, StandardCharsets.UTF_8);
    }
}
