package com.codeatlas.api;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.codeatlas.github.PrSummarizationService;
import com.codeatlas.github.dto.PullRequestBrief;
import com.codeatlas.github.dto.SummarizePullRequestRequest;

/**
 * GitHub pull-request summarization endpoint (Phase 6).
 */
@RestController
@RequestMapping("/api/v1/pull-requests")
public class PullRequestController {

    private final PrSummarizationService prSummarizationService;

    public PullRequestController(PrSummarizationService prSummarizationService) {
        this.prSummarizationService = prSummarizationService;
    }

    @PostMapping("/summarize")
    public PullRequestBrief summarize(@RequestBody SummarizePullRequestRequest request) {
        return prSummarizationService.summarize(request);
    }
}
