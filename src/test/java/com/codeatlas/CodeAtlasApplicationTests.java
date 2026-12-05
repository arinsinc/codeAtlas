package com.codeatlas;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

/**
 * Verifies the full dependency graph wires up (including the manual
 * {@code SimpleVectorStore} and {@code ChatClient} beans) without contacting a model
 * server. The default configuration selects Ollama with
 * {@code pull-model-strategy=never}, so no model server is contacted at startup.
 */
@SpringBootTest
class CodeAtlasApplicationTests {

    @Test
    void contextLoads() {
    }
}
