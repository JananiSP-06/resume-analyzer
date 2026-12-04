package com.resumeanalyzer.backend.service;

import com.resumeanalyzer.backend.dto.FormattingAnalysisResponse;
import com.resumeanalyzer.backend.dto.GeminiContentAnalysisResponse;
import com.resumeanalyzer.backend.dto.ScoreBreakdown;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ScoringServiceTest {

    private final ScoringService scoringService = new ScoringService();

    private FormattingAnalysisResponse formatting(int score) {
        FormattingAnalysisResponse f = new FormattingAnalysisResponse();
        f.setFormattingScore(score);
        f.setFormattingMax(20);
        return f;
    }

    private GeminiContentAnalysisResponse content(int keywordPercent, int quality) {
        GeminiContentAnalysisResponse c = new GeminiContentAnalysisResponse();
        c.setKeywordMatchPercent(keywordPercent);
        c.setContentQualityScore(quality);
        return c;
    }

    @Test
    void combinesFormattingKeywordAndContentIntoScoreOutOf100() {
        ScoreBreakdown result = scoringService.combine(formatting(18), content(75, 15));

        assertEquals(18, result.getFormattingScore());
        assertEquals(45, result.getKeywordMatchScore()); // 75% of 60
        assertEquals(60, result.getKeywordMatchMax());
        assertEquals(15, result.getContentQualityScore());
        assertEquals(20, result.getContentQualityMax());
        assertEquals(78, result.getFinalScore());
        assertEquals(100, result.getFinalMax());
    }

    @Test
    void clampsGeminiValuesThatAreAboveTheMaximum() {
        ScoreBreakdown result = scoringService.combine(formatting(20), content(150, 99));

        assertEquals(60, result.getKeywordMatchScore());
        assertEquals(20, result.getContentQualityScore());
        assertEquals(100, result.getFinalScore());
    }

    @Test
    void clampsNegativeGeminiValuesToZero() {
        ScoreBreakdown result = scoringService.combine(formatting(0), content(-10, -5));

        assertEquals(0, result.getKeywordMatchScore());
        assertEquals(0, result.getContentQualityScore());
        assertEquals(0, result.getFinalScore());
    }
}
