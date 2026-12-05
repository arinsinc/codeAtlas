package com.codeatlas.docs;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class DocTypeDetectorTest {

    private final DocTypeDetector detector = new DocTypeDetector();

    @Test
    void classifiesSourceCodeAsCode() {
        assertThat(detector.detect("src/main/java/Foo.java")).isEqualTo(DocType.CODE.name());
        assertThat(detector.detect("app.py")).isEqualTo(DocType.CODE.name());
        assertThat(detector.detect("build.gradle")).isEqualTo(DocType.CODE.name());
    }

    @Test
    void classifiesReadmeAnywhere() {
        assertThat(detector.detect("README.md")).isEqualTo(DocType.README.name());
        assertThat(detector.detect("docs/readme.rst")).isEqualTo(DocType.README.name());
        assertThat(detector.detect("packages/x/ReadMe.markdown")).isEqualTo(DocType.README.name());
    }

    @Test
    void classifiesChangelog() {
        assertThat(detector.detect("CHANGELOG.md")).isEqualTo(DocType.CHANGELOG.name());
        assertThat(detector.detect("docs/history.rst")).isEqualTo(DocType.CHANGELOG.name());
    }

    @Test
    void classifiesApiDoc() {
        assertThat(detector.detect("docs/api.md")).isEqualTo(DocType.API_DOC.name());
        assertThat(detector.detect("openapi.yaml")).isEqualTo(DocType.API_DOC.name());
        assertThat(detector.detect("src/api/endpoints.md")).isEqualTo(DocType.API_DOC.name());
    }

    @Test
    void classifiesGuideAndTutorial() {
        assertThat(detector.detect("docs/getting-started.md")).isEqualTo(DocType.GUIDE.name());
        assertThat(detector.detect("CONTRIBUTING.md")).isEqualTo(DocType.GUIDE.name());
        assertThat(detector.detect("docs/tutorial.md")).isEqualTo(DocType.TUTORIAL.name());
        assertThat(detector.detect("how-to-build.md")).isEqualTo(DocType.TUTORIAL.name());
    }

    @Test
    void classifiesAdr() {
        assertThat(detector.detect("docs/adr/0012-migrations.md")).isEqualTo(DocType.ADR.name());
        assertThat(detector.detect("docs/adrs/001-choose-db.md")).isEqualTo(DocType.ADR.name());
        assertThat(detector.detect("ADR-001.md")).isEqualTo(DocType.ADR.name());
    }

    @Test
    void classifiesDesign() {
        assertThat(detector.detect("docs/architecture.md")).isEqualTo(DocType.DESIGN.name());
        assertThat(detector.detect("docs/design.md")).isEqualTo(DocType.DESIGN.name());
    }

    @Test
    void classifiesRunbookAndWiki() {
        assertThat(detector.detect("docs/runbooks/deploy.md")).isEqualTo(DocType.RUNBOOK.name());
        assertThat(detector.detect("runbook-incident-response.md")).isEqualTo(DocType.RUNBOOK.name());
        assertThat(detector.detect("wiki/Home.md")).isEqualTo(DocType.WIKI.name());
    }

    @Test
    void classifiesGenericDocsUnderDocDirectoryAsReference() {
        assertThat(detector.detect("docs/anything.rst")).isEqualTo(DocType.REFERENCE.name());
    }

    @Test
    void handlesNullAndBlankPaths() {
        assertThat(detector.detect(null)).isEqualTo(DocType.CODE.name());
        assertThat(detector.detect("   ")).isEqualTo(DocType.CODE.name());
    }
}
