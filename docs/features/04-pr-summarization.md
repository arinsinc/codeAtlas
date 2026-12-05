# Feature 4 — Pull Request Summarization

## Summary

Summarize a GitHub pull request — its intent, changed areas, and risks — and produce a reviewer-ready brief.
Uses tool calling to fetch live PR data and diffs from GitHub.

## User Stories

- As a reviewer, I want a concise "what changed and why" before diving into a large diff.
- As a maintainer, I want changed files grouped by area and a list of potential risks.
- As an author, I want a generated PR description based on the actual diff.

## Functional Requirements

1. Accept a PR reference: `owner`, `repo`, `pullNumber` (or a PR URL).
2. Fetch PR metadata, changed files, and the diff via GitHub tool calling.
3. Produce a structured `PullRequestSummary`:
   - `overview` (intent + impact)
   - `changesByArea` (grouped, with files and counts)
   - `risks` (security, performance, breaking changes, missing tests)
   - `reviewChecklist` (suggested focus points for reviewers)
4. Optionally generate a PR description (`mode=description`).
5. Support configurable diff truncation for very large PRs (summarize per-file then roll up).

## Structured Output (Typed Result)

```json
{
  "pullRequest": { "owner": "acme", "repo": "shop", "number": 142 },
  "title": "Add discount engine",
  "overview": "Introduces a price calculation service with percentage discounts.",
  "changesByArea": [
    { "area": "pricing", "files": ["PriceCalculator.java", "DiscountPolicy.java"], "additions": 210, "deletions": 15 }
  ],
  "risks": [
    { "severity": "MEDIUM", "description": "No input validation on negative discount rates" }
  ],
  "reviewChecklist": ["Verify rounding behavior", "Confirm test coverage for edge cases"]
}
```

## Spring AI Building Blocks

Chat model, prompt templates, **tool calling** (`getPullRequest`, `getChangedFiles`, `getDiff`),
**structured output** (`PullRequestSummary`), conversation memory (optional for follow-up review questions).

## Edge Cases

- **Huge diff** → chunk the diff, summarize per file/area, then aggregate (map-reduce).
- **PR has no description** → generate one from the diff.
- **Rate-limited GitHub API** → surface a clear error; suggest using a GitHub App token.
- **Binary/generated files in diff** → skip or flag, don't attempt to summarize content.

## Acceptance Criteria

- [ ] Returns a valid `PullRequestSummary` for a real PR.
- [ ] `changesByArea` grouping is sensible and covers all changed files.
- [ ] At least one risk is identified for a PR with meaningful logic changes.
- [ ] Large PRs do not overflow the context window (chunking works).
- [ ] Summaries are grounded in fetched diff content (no invented file names).
