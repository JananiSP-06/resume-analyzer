package com.resumeanalyzer.backend.service;

import com.resumeanalyzer.backend.dto.GeminiContentAnalysisResponse;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LocalKeywordAnalyzerTest {

    private final LocalKeywordAnalyzer analyzer = new LocalKeywordAnalyzer();

    @Test
    void splitsJobDescriptionSkillsIntoMatchedAndMissing() {
        GeminiContentAnalysisResponse r = analyzer.analyze(
                "Built APIs with Java and Spring Boot, stored in MongoDB.",
                "Looking for Java, Spring Boot, Docker and Kubernetes experience.");

        assertTrue(r.isAiUnavailable());
        assertEquals(java.util.List.of("Java", "Spring Boot"), r.getMatchedKeywords());
        assertEquals(java.util.List.of("Docker", "Kubernetes"), r.getMissingSkills());
        assertEquals(50, r.getKeywordMatchPercent());
        assertEquals(0, r.getContentQualityScore());
        assertTrue(r.getWeakBullets().isEmpty());
    }

    @Test
    void matchesWholeWordsOnly() {
        GeminiContentAnalysisResponse r = analyzer.analyze(
                "Worked with JavaScript and MySQL.", "Needs Java and SQL.");

        assertFalse(r.getMatchedKeywords().contains("Java"));
        assertFalse(r.getMatchedKeywords().contains("SQL"));
        assertTrue(r.getMissingSkills().contains("Java"));
        assertTrue(r.getMissingSkills().contains("SQL"));
    }

    @Test
    void aliasesCountAsAMatch() {
        GeminiContentAnalysisResponse r = analyzer.analyze("Deployed on k8s.", "Kubernetes required.");

        assertEquals(java.util.List.of("Kubernetes"), r.getMatchedKeywords());
        assertEquals(100, r.getKeywordMatchPercent());
    }

    @Test
    void ordinaryEnglishWordsAreNotMistakenForSkills() {
        GeminiContentAnalysisResponse r = analyzer.analyze("", "Express interest early and excel at teamwork.");

        assertFalse(r.getMissingSkills().contains("Express.js"));
        assertFalse(r.getMissingSkills().contains("Microsoft Excel"));
    }

    @Test
    void capsTheMissingSkillList() {
        GeminiContentAnalysisResponse r = analyzer.analyze("",
                "Python Java Docker Kubernetes AWS Azure Terraform Kafka Redis");

        assertEquals(LocalKeywordAnalyzer.MAX_MISSING_SKILLS, r.getMissingSkills().size());
    }

    @Test
    void anUnrecognisedJobDescriptionGivesZeroPercentAndAnExplanation() {
        GeminiContentAnalysisResponse r = analyzer.analyze("Java", "Seeking a friendly person.");

        assertEquals(0, r.getKeywordMatchPercent());
        assertTrue(r.getOverallImpression().contains("no well-known skills"));
    }
}
