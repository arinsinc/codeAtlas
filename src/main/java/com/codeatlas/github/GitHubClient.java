package com.codeatlas.github;

import java.util.ArrayList;
import java.util.List;

import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import com.codeatlas.common.GitHubApiException;
import com.codeatlas.common.ResourceNotFoundException;
import com.codeatlas.config.CodeAtlasProperties;
import com.codeatlas.github.dto.ChangedFile;
import com.codeatlas.github.dto.PullRequest;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/**
 * Minimal, token-authenticated client for the GitHub REST API. Fetches PR metadata,
 * the list of changed files (paginated), and the raw unified diff.
 *
 * <p>Errors are normalized to {@link GitHubApiException} (upstream failure) or
 * {@link ResourceNotFoundException} (PR not found) for the API layer.</p>
 */
@Component
public class GitHubClient {

    private static final int FILES_PER_PAGE = 100;

    private static final int MAX_FILES_PAGES = 20;

    private static final MediaType DIFF_MEDIA_TYPE =
            MediaType.parseMediaType("application/vnd.github.v3.diff");

    private final RestClient restClient;

    private final ObjectMapper objectMapper;

    private final CodeAtlasProperties properties;

    public GitHubClient(RestClient.Builder builder, ObjectMapper objectMapper,
            CodeAtlasProperties properties) {
        this.objectMapper = objectMapper;
        this.properties = properties;
        this.restClient = builder.baseUrl(properties.getGithub().getBaseUrl()).build();
    }

    public PullRequest getPullRequest(String owner, String repo, int number) {
        JsonNode node = parse(getJson("/repos/{owner}/{repo}/pulls/{number}", owner, repo, number));
        return new PullRequest(
                owner,
                repo,
                number,
                text(node, "title"),
                text(node, "body"),
                text(node.at("/user/login")),
                text(node, "state"),
                text(node.at("/base/ref")),
                text(node.at("/head/ref")),
                asInt(node, "additions"),
                asInt(node, "deletions"),
                asInt(node, "changed_files"));
    }

    public List<ChangedFile> getChangedFiles(String owner, String repo, int number) {
        List<ChangedFile> files = new ArrayList<>();
        for (int page = 1; page <= MAX_FILES_PAGES; page++) {
            String json = getJson("/repos/{owner}/{repo}/pulls/{number}/files?per_page={perPage}&page={page}",
                    owner, repo, number, FILES_PER_PAGE, page);
            JsonNode array = parse(json);
            if (!array.isArray() || array.isEmpty()) {
                break;
            }
            for (JsonNode item : array) {
                files.add(new ChangedFile(
                        text(item, "filename"),
                        text(item, "status"),
                        asInt(item, "additions"),
                        asInt(item, "deletions"),
                        asInt(item, "changes"),
                        text(item, "patch")));
            }
            if (array.size() < FILES_PER_PAGE) {
                break;
            }
        }
        return files;
    }

    public String getDiff(String owner, String repo, int number) {
        return get("/repos/{owner}/{repo}/pulls/{number}", DIFF_MEDIA_TYPE, owner, repo, number);
    }

    private String getJson(String uri, Object... uriVars) {
        return get(uri, MediaType.APPLICATION_JSON, uriVars);
    }

    private String get(String uri, MediaType accept, Object... uriVars) {
        RestClient.RequestHeadersSpec<?> spec = restClient.get().uri(uri, uriVars).accept(accept);
        String authorization = authorization();
        if (authorization != null) {
            spec = spec.header("Authorization", authorization);
        }
        try {
            String body = spec.retrieve().body(String.class);
            return body == null ? "" : body;
        }
        catch (RestClientResponseException ex) {
            if (ex.getStatusCode() != null && ex.getStatusCode().value() == 404) {
                throw new ResourceNotFoundException("PR_NOT_FOUND", "Pull request not found");
            }
            int status = ex.getStatusCode() != null ? ex.getStatusCode().value() : 0;
            throw new GitHubApiException(status, "GitHub API error (" + status + "): " + ex.getMessage());
        }
    }

    private JsonNode parse(String json) {
        try {
            return objectMapper.readTree(json);
        }
        catch (JacksonException ex) {
            throw new GitHubApiException("Could not parse GitHub response: " + ex.getMessage());
        }
    }

    private String authorization() {
        String token = properties.getGithub().getToken();
        if (token == null || token.isBlank()) {
            return null;
        }
        return "Bearer " + token.trim();
    }

    private String text(JsonNode node, String field) {
        JsonNode value = node.get(field);
        return value == null || value.isNull() ? "" : value.asText();
    }

    private String text(JsonNode node) {
        return node == null || node.isNull() ? "" : node.asText();
    }

    private int asInt(JsonNode node, String field) {
        JsonNode value = node.get(field);
        return value == null || value.isNull() ? 0 : value.asInt();
    }
}
