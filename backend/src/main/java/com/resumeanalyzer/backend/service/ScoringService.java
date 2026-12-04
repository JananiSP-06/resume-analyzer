package com.resumeanalyzer.backend.service;

import com.resumeanalyzer.backend.dto.FormattingAnalysisResponse;
import com.resumeanalyzer.backend.dto.GeminiContentAnalysisResponse;
import com.resumeanalyzer.backend.dto.ScoreBreakdown;
import org.springframework.stereotype.Service;

@Service
public class ScoringService {

    private static final int KEYWORD_MATCH_MAX = 60;
    private static final int CONTENT_QUALITY_MAX = 20;

    /**
     * Step 5 of the blueprint: combine the deterministic formatting score
     * (out of 20, from StructuralAnalysisService) with Gemini's semantic
     * scores (keyword match out of 60, content quality out of 20) into a
     * single weighted score out of 100.
     */
    public ScoreBreakdown combine(FormattingAnalysisResponse formatting, GeminiContentAnalysisResponse content) {
        ScoreBreakdown breakdown = new ScoreBreakdown();

        breakdown.setFormattingScore(formatting.getFormattingScore());
        breakdown.setFormattingMax(formatting.getFormattingMax());

        int keywordScore = Math.round((content.getKeywordMatchPercent() / 100f) * KEYWORD_MATCH_MAX);
        breakdown.setKeywordMatchScore(clamp(keywordScore, KEYWORD_MATCH_MAX));
        breakdown.setKeywordMatchMax(KEYWORD_MATCH_MAX);

        breakdown.setContentQualityScore(clamp(content.getContentQualityScore(), CONTENT_QUALITY_MAX));
        breakdown.setContentQualityMax(CONTENT_QUALITY_MAX);

        int finalScore = breakdown.getFormattingScore() + breakdown.getKeywordMatchScore() + breakdown.getContentQualityScore();
        int finalMax = formatting.getFormattingMax() + KEYWORD_MATCH_MAX + CONTENT_QUALITY_MAX;

        breakdown.setFinalScore(finalScore);
        breakdown.setFinalMax(finalMax);

        return breakdown;
    }

    private int clamp(int value, int max) {
        return Math.max(0, Math.min(value, max));
    }
}
