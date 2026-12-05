package com.codeatlas.tests;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.converter.BeanOutputConverter;
import org.springframework.stereotype.Service;

import com.codeatlas.common.CodeTarget;
import com.codeatlas.common.StructuredOutputException;
import com.codeatlas.config.CodeAtlasProperties;
import com.codeatlas.tests.dto.TestGenerationRequest;
import com.codeatlas.tests.dto.TestPlan;
import com.codeatlas.tools.WorkspaceFiles;

/**
 * Drafts tests as a typed {@link TestPlan} using a {@link BeanOutputConverter}.
 * Detect the project's test style first, read the target file, prompt the model for a
 * JSON-schema-compliant result, and retry with a corrective prompt on parse failures.
 */
@Service
public class TestGenerationService {

    private static final int MAX_RETRIES = 3;

    private static final int MAX_TARGET_LINES = 400;

    private final ChatClient chatClient;

    private final TestStyleDetector styleDetector;

    private final WorkspaceFiles workspaceFiles;

    private final CodeAtlasProperties properties;

    public TestGenerationService(ChatClient chatClient, TestStyleDetector styleDetector,
            WorkspaceFiles workspaceFiles, CodeAtlasProperties properties) {
        this.chatClient = chatClient;
        this.styleDetector = styleDetector;
        this.workspaceFiles = workspaceFiles;
        this.properties = properties;
    }

    public TestPlan generate(TestGenerationRequest request) {
        String framework = resolveFramework(request);
        String targetContext = readTarget(request.target());

        BeanOutputConverter<TestPlan> converter = new BeanOutputConverter<>(TestPlan.class);
        String system = buildSystem(framework, converter.getFormat());
        String user = buildUser(request.target(), targetContext);

        String raw = call(system, user);
        for (int attempt = 1; attempt <= MAX_RETRIES; attempt++) {
            try {
                return converter.convert(raw);
            }
            catch (RuntimeException ex) {
                if (attempt == MAX_RETRIES) {
                    throw new StructuredOutputException(
                            "Model output could not be parsed into a TestPlan after " + MAX_RETRIES + " attempts",
                            ex);
                }
                String corrective = system
                        + "\nYour previous response was not valid JSON matching the schema ("
                        + ex.getMessage() + "). Respond again with ONLY valid JSON matching the schema.\n";
                raw = call(corrective, user);
            }
        }
        // Unreachable: the loop always returns or throws.
        throw new StructuredOutputException("Model output could not be parsed into a TestPlan", null);
    }

    private String resolveFramework(TestGenerationRequest request) {
        if (request.frameworkOverride() != null && !request.frameworkOverride().isBlank()) {
            return request.frameworkOverride();
        }
        return styleDetector.detect();
    }

    private String readTarget(CodeTarget target) {
        if (target.path() == null || target.path().isBlank()) {
            return "";
        }
        try {
            Path file = workspaceFiles.resolve(target.path());
            if (!Files.isRegularFile(file)) {
                return "(target file not found: " + target.path() + ")";
            }
            List<String> lines = workspaceFiles.readAllLines(file);
            int max = Math.min(lines.size(), MAX_TARGET_LINES);
            StringBuilder sb = new StringBuilder("Target file ").append(target.path()).append(":\n");
            for (int i = 0; i < max; i++) {
                sb.append(i + 1).append(": ").append(lines.get(i)).append('\n');
            }
            if (lines.size() > max) {
                sb.append("... (truncated to ").append(max).append(" lines)\n");
            }
            return sb.toString();
        }
        catch (IOException ex) {
            return "(could not read target file: " + ex.getMessage() + ")";
        }
    }

    private String buildSystem(String framework, String format) {
        return """
                You are codeAtlas, an expert test author. Draft unit and integration tests for the
                given target, consistent with the project's existing test conventions.
                Test framework/style to use: %s
                Requirements:
                - Include the happy path, at least one edge case, and at least one error/exception path.
                - Name each case clearly and list the mocks/stubs and assertions it needs.
                - Provide runnable-looking test source code in the generated language/framework.
                - Return ONLY the JSON object described below, with no code fences or commentary.

                %s
                """.formatted(framework, format);
    }

    private String buildUser(CodeTarget target, String targetContext) {
        StringBuilder prompt = new StringBuilder("Draft tests for the following target");
        if (target.type() != null) {
            prompt.append(" (type ").append(target.type().name().toLowerCase()).append(')');
        }
        if (target.symbol() != null && !target.symbol().isBlank()) {
            prompt.append("\nSymbol: ").append(target.symbol());
        }
        if (target.path() != null && !target.path().isBlank()) {
            prompt.append("\nPath: ").append(target.path());
        }
        if (target.description() != null && !target.description().isBlank()) {
            prompt.append("\nDescription: ").append(target.description());
        }
        prompt.append('\n');
        if (!targetContext.isBlank()) {
            prompt.append('\n').append(targetContext);
        }
        return prompt.toString();
    }

    private String call(String system, String user) {
        String content = chatClient.prompt()
                .system(system)
                .user(user)
                .call()
                .content();
        return content == null ? "" : content;
    }
}
