package com.codeatlas.api;

import java.util.List;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.codeatlas.docs.DocsService;
import com.codeatlas.docs.dto.DocChunk;
import com.codeatlas.docs.dto.DocsSearchRequest;

/**
 * Documentation semantic-search endpoint (Phase 7).
 */
@RestController
@RequestMapping("/api/v1/docs")
public class DocsSearchController {

    private final DocsService docsService;

    public DocsSearchController(DocsService docsService) {
        this.docsService = docsService;
    }

    @PostMapping("/search")
    public List<DocChunk> search(@RequestBody DocsSearchRequest request) {
        return docsService.search(request);
    }
}
