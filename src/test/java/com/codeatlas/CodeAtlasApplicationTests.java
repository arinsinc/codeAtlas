package com.codeatlas;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

/**
 * Verifies the full dependency graph wires up (including the manual
 * {@code SimpleVectorStore} and {@code ChatClient} beans) without contacting a model
 * server.
 */
@SpringBootTest(properties = "spring.ai.ollama.init.pull-model-strategy=never")
@ActiveProfiles("dev")
class CodeAtlasApplicationTests {

    @Test
    void contextLoads() {
    }
}
