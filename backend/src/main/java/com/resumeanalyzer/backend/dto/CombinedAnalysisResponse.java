package com.resumeanalyzer.backend.dto;

import java.util.List;

public class CombinedAnalysisResponse {

    private FormattingAnalysisResponse formatting;
    private GeminiContentAnalysisResponse content;
    private List<SkillRecommendation> skillRecommendations;

    public CombinedAnalysisResponse() {
    }

    public CombinedAnalysisResponse(FormattingAnalysisResponse formatting,
                                     GeminiContentAnalysisResponse content,
                                     List<SkillRecommendation> skillRecommendations) {
        this.formatting = formatting;
        this.content = content;
        this.skillRecommendations = skillRecommendations;
    }

    public FormattingAnalysisResponse getFormatting() {
        return formatting;
    }

    public void setFormatting(FormattingAnalysisResponse formatting) {
        this.formatting = formatting;
    }

    public GeminiContentAnalysisResponse getContent() {
        return content;
    }

    public void setContent(GeminiContentAnalysisResponse content) {
        this.content = content;
    }

    public List<SkillRecommendation> getSkillRecommendations() {
        return skillRecommendations;
    }

    public void setSkillRecommendations(List<SkillRecommendation> skillRecommendations) {
        this.skillRecommendations = skillRecommendations;
    }
}
