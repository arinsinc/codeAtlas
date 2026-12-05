# Feature 4 — Pull Request Summarization

## Summary

Summarize a GitHub pull request — its intent, changed areas, and risks — and produce a reviewer-ready brief.
Uses tool calling to fetch live PR data and diffs from GitHub.

## User Stories

- As a reviewer, I want a concise "what changed and why" before diving into a large diff.
- As a maintainer, I want changed files grouped by area and a list of potential risks.
- As an author, I want a generated PR description based on the actual diff.

## Functional Requirements

1. Accept a PR reference: `owner`, `repo`, `pullNumber` (or a PR URL in `url`).
2. Fetch PR metadata, changed files, and the diff via GitHub tool calling.
3. Produce a structured `PullRequestSummary`:
   - `summary` (high-level intent + impact)
   - `changes` (one entry per meaningful change, with `path` + `summary`)
   - `risks` (each with `area`, `description`, and `severity`)
   - `testSuggestions` (concrete verification steps for reviewers)
4. Optionally generate a PR description (`mode=description`) returned as Markdown in `description`.
5. Support configurable diff truncation for very large PRs (summarize per chunk, then roll up).

## Request / Response

**Request** (`POST /api/v1/pull-requests/summarize`): either a full reference or a URL.

```json
{ "owner": "acme", "repo": "shop", "pullNumber": 142, "mode": "summary" }
```
```json
{ "url": "https://github.com/acme/shop/pull/142", "mode": "description" }
```

The response is a `PullRequestBrief`: deterministic PR metadata plus `changedFiles`, and
exactly one of `summary` (structured) or `description` (Markdown), depending on `mode`.

**Structured summary** (`mode=summary`):
```json
{
  "owner": "acme", "repo": "shop", "number": 142,
  "title": "Add discount engine",
  "author": "ada", "state": "open",
  "baseRef": "main", "headRef": "feature/discounts",
  "additions": 210, "deletions": 15,
  "changedFiles": [ { "filename": "PriceCalculator.java", "status": "added", "additions": 120, "deletions": 0 } ],
  "summary": "Introduces a price calculation service with percentage discounts.",
  "changes": [
    { "path": "src/main/java/.../PriceCalculator.java", "summary": "Adds discount rate calculation." },
    { "path": "src/main/java/.../DiscountPolicy.java", "summary": "Encapsulates discount rules." }
  ],
  "risks": [
    { "area": "pricing", "description": "No input validation on negative discount rates", "severity": "medium" }
  ],
  "testSuggestions": ["Verify rounding behavior", "Confirm test coverage for edge cases"],
  "description": null
}
```

**Generated description** (`mode=description`) returns the same envelope with `summary` as
`null` and `description` containing Markdown sections (`## Summary`, `## What changed`,
`## Why`, `## How to test`, `## Notes / Risks`).

## Spring AI Building Blocks

Chat model, prompt templates, **tool calling** (`getPullRequest`, `getChangedFiles`, `getDiff`),
**structured output** (`PullRequestSummary`), conversation memory (optional for follow-up review questions).

## Edge Cases

- **Huge diff** → chunk the diff, summarize per file/area, then aggregate (map-reduce).
- **PR has no description** → generate one from the diff.
- **Rate-limited GitHub API** → surface a clear error; suggest using a GitHub App token.
- **Binary/generated files in diff** → skip or flag, don't attempt to summarize content.

## Acceptance Criteria

- [ ] Returns a valid `PullRequestBrief` for a real PR, with either `summary` or `description` populated.
- [ ] `changes` covers all changed files and is grounded in the fetched diff (no invented file names).
- [ ] At least one risk is identified for a PR with meaningful logic changes.
- [ ] Large PRs do not overflow the context window (chunking works).
- [ ] `mode=description` returns a usable Markdown description based on the diff.
- [ ] A PR URL alone is sufficient to resolve `owner`, `repo`, and `number`.
