package com.codeatlas.github;

import java.util.ArrayList;
import java.util.List;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.converter.BeanOutputConverter;
import org.springframework.stereotype.Service;

import com.codeatlas.common.StructuredOutputException;
import com.codeatlas.config.CodeAtlasProperties;
import com.codeatlas.github.dto.ChangedFile;
import com.codeatlas.github.dto.PullRequest;
import com.codeatlas.github.dto.PullRequestBrief;
import com.codeatlas.github.dto.PullRequestSummary;
import com.codeatlas.github.dto.SummarizePullRequestRequest;

/**
 * Fetches a live pull request from GitHub and produces a structured, reviewer-ready
 * summary. Large diffs are summarized with a map-reduce strategy: the diff is chunked,
 * each chunk is summarized independently (map), then the partial summaries are
 * combined into the final {@link PullRequestSummary} (reduce).
 */
@Service
public class PrSummarizationService {

    private static final int MAX_RETRIES = 3;

    private final GitHubClient githubClient;

    private final DiffChunker diffChunker;

    private final ChatClient chatClient;

    private final CodeAtlasProperties properties;

    public PrSummarizationService(GitHubClient githubClient, DiffChunker diffChunker,
            ChatClient chatClient, CodeAtlasProperties properties) {
        this.githubClient = githubClient;
        this.diffChunker = diffChunker;
        this.chatClient = chatClient;
        this.properties = properties;
    }

    public PullRequestBrief summarize(SummarizePullRequestRequest request) {
        PullRequest pr = githubClient.getPullRequest(request.owner(), request.repo(), request.number());
        List<ChangedFile> files = githubClient.getChangedFiles(request.owner(), request.repo(), request.number());
        String diff = githubClient.getDiff(request.owner(), request.repo(), request.number());

        BeanOutputConverter<PullRequestSummary> converter = new BeanOutputConverter<>(PullRequestSummary.class);
        String system = system(converter);
        String user;
        String raw;

        if (diff == null || diff.isBlank()) {
            user = userNoDiff(pr, files);
            raw = call(system, user);
        }
        else {
            int chunkChars = properties.getGithub().getDiffChunkChars();
            List<String> chunks = diffChunker.chunk(diff, chunkChars);

            if (chunks.size() <= 1) {
                user = userSinglePass(pr, files, chunks.isEmpty() ? "" : chunks.get(0));
            }
            else {
                List<String> partials = new ArrayList<>();
                for (String chunk : chunks) {
                    partials.add(mapChunk(chunk));
                }
                user = userReduce(pr, files, partials);
            }
            raw = call(system, user);
        }

        PullRequestSummary summary = parseWithRetry(converter, raw, system, user);
        return new PullRequestBrief(
                pr.owner(), pr.repo(), pr.number(), pr.title(), pr.author(), pr.state(),
                pr.baseRef(), pr.headRef(), pr.additions(), pr.deletions(), files, summary);
    }

    private String mapChunk(String chunk) {
        String prompt = """
                You are summarizing one part of a pull request diff for a code reviewer.
                Produce a concise bullet list capturing: which files/areas are touched, the
                nature of each change, and any notable risks (logic, security, performance,
                or test gaps). Use plain text; no code fences.
                """;
        String raw = chatClient.prompt()
                .system(prompt)
                .user("Diff section:\n" + chunk)
                .call()
                .content();
        return raw == null ? "" : raw;
    }

    private PullRequestSummary parseWithRetry(BeanOutputConverter<PullRequestSummary> converter,
            String raw, String system, String user) {
        for (int attempt = 1; attempt <= MAX_RETRIES; attempt++) {
            try {
                return converter.convert(raw);
            }
            catch (RuntimeException ex) {
                if (attempt == MAX_RETRIES) {
                    throw new StructuredOutputException(
                            "Model output could not be parsed into a PullRequestSummary after "
                                    + MAX_RETRIES + " attempts",
                            ex);
                }
                String corrective = system
                        + "\nYour previous response was not valid JSON matching the schema ("
                        + ex.getMessage() + "). Respond again with ONLY valid JSON matching the schema.\n";
                raw = call(corrective, user);
            }
        }
        throw new StructuredOutputException("Model output could not be parsed into a PullRequestSummary", null);
    }

    private String system(BeanOutputConverter<PullRequestSummary> converter) {
        return """
                You are a senior code reviewer producing a pull request brief.
                Requirements:
                - `summary`: a concise, high-level overview of the PR's purpose and impact.
                - `changes`: one entry per meaningful change, with the file path and a one-line description.
                - `risks`: only real risks (logic, security, performance, data, or test gaps); empty if none.
                - `testSuggestions`: concrete verification steps a reviewer should run or ask for.
                - Return ONLY the JSON object described below, with no code fences or commentary.

                %s
                """.formatted(converter.getFormat());
    }

    private String userSinglePass(PullRequest pr, List<ChangedFile> files, String diff) {
        return prContext(pr) + "\n" + filesContext(files) + "\n\nDIFF:\n" + diff;
    }

    private String userNoDiff(PullRequest pr, List<ChangedFile> files) {
        return prContext(pr) + "\n" + filesContext(files)
                + "\n\n(No textual diff was available; base the summary on the metadata and file list.)";
    }

    private String userReduce(PullRequest pr, List<ChangedFile> files, List<String> partials) {
        StringBuilder sb = new StringBuilder(prContext(pr)).append('\n').append(filesContext(files));
        sb.append("\n\nPARTIAL SUMMARIES:\n");
        for (int i = 0; i < partials.size(); i++) {
            sb.append("\n--- chunk ").append(i + 1).append(" ---\n").append(partials.get(i));
        }
        return sb.toString();
    }

    private String prContext(PullRequest pr) {
        return "PR #" + pr.number() + " in " + pr.owner() + "/" + pr.repo() + "\n"
                + "Title: " + pr.title() + "\n"
                + "Author: " + pr.author() + "\n"
                + "State: " + pr.state() + "\n"
                + "Base: " + pr.baseRef() + ", Head: " + pr.headRef() + "\n"
                + "Changes: +" + pr.additions() + " -" + pr.deletions()
                + " across " + pr.changedFiles() + " files\n"
                + "Description: " + (pr.body() == null || pr.body().isBlank() ? "(none)" : pr.body());
    }

    private String filesContext(List<ChangedFile> files) {
        if (files == null || files.isEmpty()) {
            return "\nChanged files: (none)";
        }
        StringBuilder sb = new StringBuilder("\nChanged files:\n");
        for (ChangedFile file : files) {
            sb.append("- ").append(file.filename())
                    .append(" [").append(file.status()).append("] ")
                    .append('+').append(file.additions()).append(" -").append(file.deletions())
                    .append('\n');
        }
        return sb.toString();
    }

    private String call(String system, String user) {
        String content = chatClient.prompt().system(system).user(user).call().content();
        return content == null ? "" : content;
    }
}
