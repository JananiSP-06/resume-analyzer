package com.resumeanalyzer.backend.service;

import com.resumeanalyzer.backend.dto.FormattingAnalysisResponse;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StructuralAnalysisServiceTest {

    private static final String FULL_TEXT = "Experience Education Skills";

    private final StructuralAnalysisService service = new StructuralAnalysisService();

    private ExtractedPdfData pdf(String text, int pages, Set<String> fonts, List<Float> xs, int images) {
        return new ExtractedPdfData(text, pages, fonts, xs, images);
    }

    private List<Float> singleColumn() {
        return Collections.nCopies(20, 72f);
    }

    private List<Float> twoColumns() {
        List<Float> xs = new ArrayList<>();
        xs.addAll(Collections.nCopies(10, 72f));
        xs.addAll(Collections.nCopies(10, 350f));
        return xs;
    }

    @Test
    void cleanSingleColumnResumeGetsFullMarks() {
        FormattingAnalysisResponse r = service.analyze(pdf(FULL_TEXT, 1, Set.of("Arial"), singleColumn(), 0));

        assertEquals(20, r.getFormattingScore());
        assertFalse(r.isMultiColumnDetected());
        assertFalse(r.isEmbeddedImagesDetected());
        assertTrue(r.getMissingSections().isEmpty());
        assertTrue(r.getIssues().isEmpty());
    }

    @Test
    void twoColumnLayoutIsDetectedAndPenalised() {
        FormattingAnalysisResponse r = service.analyze(pdf(FULL_TEXT, 1, Set.of("Arial"), twoColumns(), 0));

        assertTrue(r.isMultiColumnDetected());
        assertEquals(14, r.getFormattingScore()); // 20 - 6
        assertEquals(1, r.getIssues().size());
    }

    @Test
    void tooFewLinesIsNeverTreatedAsMultiColumn() {
        List<Float> fewLines = List.of(72f, 350f, 72f, 350f);

        FormattingAnalysisResponse r = service.analyze(pdf(FULL_TEXT, 1, Set.of("Arial"), fewLines, 0));

        assertFalse(r.isMultiColumnDetected());
    }

    @Test
    void embeddedImagesAreFlaggedAndPenalised() {
        FormattingAnalysisResponse r = service.analyze(pdf(FULL_TEXT, 1, Set.of("Arial"), singleColumn(), 2));

        assertTrue(r.isEmbeddedImagesDetected());
        assertEquals(16, r.getFormattingScore()); // 20 - 4
    }

    @Test
    void missingSectionsAreListedAndCostTwoPointsEach() {
        FormattingAnalysisResponse r = service.analyze(pdf("Skills", 1, Set.of("Arial"), singleColumn(), 0));

        assertEquals(List.of("Experience", "Education"), r.getMissingSections());
        assertEquals(16, r.getFormattingScore()); // 20 - 2 * 2
    }

    @Test
    void tooManyFontsAndTooManyPagesArePenalised() {
        Set<String> fonts = Set.of("A", "B", "C", "D");

        FormattingAnalysisResponse r = service.analyze(pdf(FULL_TEXT, 3, fonts, singleColumn(), 0));

        assertEquals(14, r.getFormattingScore()); // 20 - 4 (fonts) - 2 (pages)
        assertEquals(2, r.getIssues().size());
    }

    @Test
    void scoreNeverGoesBelowZero() {
        Set<String> fonts = Set.of("A", "B", "C", "D");

        FormattingAnalysisResponse r = service.analyze(pdf("nothing useful", 5, fonts, twoColumns(), 3));

        assertTrue(r.getFormattingScore() >= 0);
        assertEquals(20, r.getFormattingMax());
    }
}
