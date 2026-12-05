package com.codeatlas.config;

import java.util.Set;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Application-level configuration bound to the {@code codeatlas.*} namespace.
 */
@ConfigurationProperties(prefix = "codeatlas")
public class CodeAtlasProperties {

    /** System prompt attached to the shared ChatClient. */
    private String systemPrompt = "You are codeAtlas, an expert software-engineering assistant.";

    private final VectorStore vectorStore = new VectorStore();

    private final Ingestion ingestion = new Ingestion();

    private final Rag rag = new Rag();

    private final Memory memory = new Memory();

    private final Workspace workspace = new Workspace();

    public String getSystemPrompt() {
        return systemPrompt;
    }

    public void setSystemPrompt(String systemPrompt) {
        this.systemPrompt = systemPrompt;
    }

    public VectorStore getVectorStore() {
        return vectorStore;
    }

    public Ingestion getIngestion() {
        return ingestion;
    }

    public Rag getRag() {
        return rag;
    }

    public Memory getMemory() {
        return memory;
    }

    public Workspace getWorkspace() {
        return workspace;
    }

    public static class VectorStore {

        private String path = "data/vector-store.json";

        public String getPath() {
            return path;
        }

        public void setPath(String path) {
            this.path = path;
        }
    }

    public static class Ingestion {

        private String statePath = "data/ingestion-state.json";

        private int defaultChunkSize = 800;

        private int defaultChunkOverlap = 100;

        private long maxFileSizeBytes = 1_048_576L;

        /** Directory names that are always skipped during crawling. */
        private Set<String> excludedDirectories = Set.of(
                ".git", ".idea", ".gradle", ".mvn", ".svn", ".hg",
                "node_modules", "target", "build", "dist", "out",
                ".next", ".nuxt", ".cache", "venv", ".venv", "vendor",
                "__pycache__", "coverage", ".tox");

        public String getStatePath() {
            return statePath;
        }

        public void setStatePath(String statePath) {
            this.statePath = statePath;
        }

        public int getDefaultChunkSize() {
            return defaultChunkSize;
        }

        public void setDefaultChunkSize(int defaultChunkSize) {
            this.defaultChunkSize = defaultChunkSize;
        }

        public int getDefaultChunkOverlap() {
            return defaultChunkOverlap;
        }

        public void setDefaultChunkOverlap(int defaultChunkOverlap) {
            this.defaultChunkOverlap = defaultChunkOverlap;
        }

        public long getMaxFileSizeBytes() {
            return maxFileSizeBytes;
        }

        public void setMaxFileSizeBytes(long maxFileSizeBytes) {
            this.maxFileSizeBytes = maxFileSizeBytes;
        }

        public Set<String> getExcludedDirectories() {
            return excludedDirectories;
        }

        public void setExcludedDirectories(Set<String> excludedDirectories) {
            this.excludedDirectories = excludedDirectories;
        }
    }

    public static class Rag {

        /** Number of top chunks retrieved per question. */
        private int topK = 5;

        /** Minimum cosine similarity (0.0 = accept all) for a chunk to be included. */
        private double similarityThreshold = 0.0;

        public int getTopK() {
            return topK;
        }

        public void setTopK(int topK) {
            this.topK = topK;
        }

        public double getSimilarityThreshold() {
            return similarityThreshold;
        }

        public void setSimilarityThreshold(double similarityThreshold) {
            this.similarityThreshold = similarityThreshold;
        }
    }

    public static class Memory {

        /** Rolling window size for per-conversation chat memory. */
        private int maxMessages = 20;

        public int getMaxMessages() {
            return maxMessages;
        }

        public void setMaxMessages(int maxMessages) {
            this.maxMessages = maxMessages;
        }
    }

    public static class Workspace {

        /**
         * Base directory used by the read-only file tools ({@code readFile},
         * {@code listDirectory}, {@code searchCode}, {@code getFileHistory}). Paths
         * passed to those tools are resolved against this root and sandboxed to it.
         */
        private String root = ".";

        public String getRoot() {
            return root;
        }

        public void setRoot(String root) {
            this.root = root;
        }
    }
}
