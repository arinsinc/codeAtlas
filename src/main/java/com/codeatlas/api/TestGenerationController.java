package com.codeatlas.api;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.codeatlas.tests.TestGenerationService;
import com.codeatlas.tests.dto.TestGenerationRequest;
import com.codeatlas.tests.dto.TestPlan;

/**
 * Test-generation endpoint (Phase 5).
 */
@RestController
@RequestMapping("/api/v1/tests")
public class TestGenerationController {

    private final TestGenerationService testGenerationService;

    public TestGenerationController(TestGenerationService testGenerationService) {
        this.testGenerationService = testGenerationService;
    }

    @PostMapping("/generate")
    public TestPlan generate(@RequestBody TestGenerationRequest request) {
        return testGenerationService.generate(request);
    }
}
