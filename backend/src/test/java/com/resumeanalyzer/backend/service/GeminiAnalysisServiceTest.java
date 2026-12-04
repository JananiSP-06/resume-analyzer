package com.resumeanalyzer.backend.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.resumeanalyzer.backend.dto.GeminiContentAnalysisResponse;
import com.resumeanalyzer.backend.dto.SkillRecommendation;
import com.resumeanalyzer.backend.exception.GeminiApiException;
import com.resumeanalyzer.backend.exception.GeminiUnavailableException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class GeminiAnalysisServiceTest {

    private static final String VALID_JSON = """
            {"keywordMatchPercent":70,"contentQualityScore":14,
             "matchedKeywords":["Java"],"missingSkills":["Docker"],
             "weakBullets":[],"overallImpression":"Solid fit."}
            """;

    private static final String COMBINED_JSON = """
            {"keywordMatchPercent":70,"contentQualityScore":14,
             "matchedKeywords":["Java"],"missingSkills":["Docker","AWS"],
             "weakBullets":[],"overallImpression":"Solid fit.",
             "skillRecommendations":[
               {"skill":"Docker","youtubeSearchQuery":"docker tutorial",
                "courseSuggestion":"Udemy: Docker Mastery","miniProjectIdea":"Containerise an app",
                "estimatedLearningTime":"1 week"},
               {"skill":"AWS","youtubeSearchQuery":"aws basics",
                "courseSuggestion":"Coursera: AWS Fundamentals","miniProjectIdea":"Deploy to EC2",
                "estimatedLearningTime":"2 weeks"}]}
            """;

    private GeminiClient client;
    private GeminiAnalysisService service;

    @BeforeEach
    void setUp() {
        client = mock(GeminiClient.class);
        service = new GeminiAnalysisService(client, new ObjectMapper(),
                new GeminiResponseCache(60_000L, 50, System::currentTimeMillis));
    }

    @Test
    void parsesAValidContentAnalysisResponse() {
        when(client.generateJson(anyString())).thenReturn(VALID_JSON);

        GeminiContentAnalysisResponse result = service.analyzeContent("resume text", "job description");

        assertEquals(70, result.getKeywordMatchPercent());
        assertEquals(14, result.getContentQualityScore());
        assertEquals(List.of("Java"), result.getMatchedKeywords());
        assertEquals(List.of("Docker"), result.getMissingSkills());
    }

    @Test
    void malformedJsonBecomesAGeminiApiException() {
        when(client.generateJson(anyString())).thenReturn("this is not json");

        assertThrows(GeminiApiException.class, () -> service.analyzeContent("resume", "jd"));
    }

    @Test
    void malformedResponsesAreNotCached() {
        when(client.generateJson(anyString())).thenReturn("this is not json", VALID_JSON);

        assertThrows(GeminiApiException.class, () -> service.analyzeContent("resume", "jd"));
        GeminiContentAnalysisResponse second = service.analyzeContent("resume", "jd");

        assertEquals(70, second.getKeywordMatchPercent());
        verify(client, times(2)).generateJson(anyString());
    }

    @Test
    void identicalResumeAndJobDescriptionOnlyCallGeminiOnce() {
        when(client.generateJson(anyString())).thenReturn(VALID_JSON);

        service.analyzeContent("resume", "jd");
        service.analyzeContent("resume", "jd");

        verify(client, times(1)).generateJson(anyString());
    }

    @Test
    void aDifferentJobDescriptionIsNotServedFromTheCache() {
        when(client.generateJson(anyString())).thenReturn(VALID_JSON);

        service.analyzeContent("resume", "jd one");
        service.analyzeContent("resume", "jd two");

        verify(client, times(2)).generateJson(anyString());
    }

    @Test
    void recommendationsComeFromTheSameCallWhenTheModelIncludesThem() {
        when(client.generateJson(anyString())).thenReturn(COMBINED_JSON);

        GeminiContentAnalysisResponse content = service.analyzeContent("resume", "jd");
        List<SkillRecommendation> recs = service.recommendationsFor(content, "jd");

        assertEquals(2, recs.size());
        assertEquals("Docker", recs.get(0).getSkill());
        assertEquals("Udemy: Docker Mastery", recs.get(0).getCourseSuggestion());
        assertEquals("AWS", recs.get(1).getSkill());
        verify(client, times(1)).generateJson(anyString()); // analysis + recommendations = 1 call
    }

    @Test
    void neverMakesPerSkillCallsWhenTheModelOmitsRecommendations() {
        // VALID_JSON has missingSkills ["Docker"] but no skillRecommendations
        when(client.generateJson(anyString())).thenReturn(VALID_JSON);

        GeminiContentAnalysisResponse content = service.analyzeContent("resume", "jd");
        List<SkillRecommendation> recs = service.recommendationsFor(content, "jd");

        assertTrue(recs.isEmpty());
        verify(client, times(1)).generateJson(anyString()); // no extra call per skill
    }

    @Test
    void recommendationsAreCappedAtSix() {
        StringBuilder skills = new StringBuilder();
        StringBuilder recs = new StringBuilder();
        for (int i = 1; i <= 8; i++) {
            skills.append(i > 1 ? "," : "").append("\"Skill").append(i).append("\"");
            recs.append(i > 1 ? "," : "").append("{\"skill\":\"Skill").append(i)
                    .append("\",\"youtubeSearchQuery\":\"q\",\"courseSuggestion\":\"Udemy: c\",")
                    .append("\"miniProjectIdea\":\"p\",\"estimatedLearningTime\":\"1 week\"}");
        }
        when(client.generateJson(anyString())).thenReturn(
                "{\"keywordMatchPercent\":50,\"contentQualityScore\":10,\"matchedKeywords\":[],"
                        + "\"missingSkills\":[" + skills + "],\"weakBullets\":[],\"overallImpression\":\"ok\","
                        + "\"skillRecommendations\":[" + recs + "]}");

        GeminiContentAnalysisResponse content = service.analyzeContent("resume", "jd");
        List<SkillRecommendation> result = service.recommendationsFor(content, "jd");

        assertEquals(6, result.size());
        assertEquals("Skill1", result.get(0).getSkill());
        assertEquals("Skill6", result.get(5).getSkill());
    }

    @Test
    void blankRecommendationFieldsGetSafeDefaultsSoTheFrontendNeverSeesNulls() {
        when(client.generateJson(anyString())).thenReturn(
                "{\"keywordMatchPercent\":50,\"contentQualityScore\":10,\"matchedKeywords\":[],"
                        + "\"missingSkills\":[\"Docker\"],\"weakBullets\":[],\"overallImpression\":\"ok\","
                        + "\"skillRecommendations\":[{\"skill\":\"Docker\"}]}");

        GeminiContentAnalysisResponse content = service.analyzeContent("resume", "jd");
        SkillRecommendation rec = service.recommendationsFor(content, "jd").get(0);

        assertEquals("Docker tutorial for beginners", rec.getYoutubeSearchQuery());
        assertEquals("Udemy: Docker course", rec.getCourseSuggestion());
    }

    @Test
    void fallsBackToALocalKeywordEstimateWhenGeminiIsUnavailable() {
        when(client.generateJson(anyString()))
                .thenThrow(new GeminiUnavailableException("HTTP 503 from gemini", null));

        GeminiContentAnalysisResponse result = service.analyzeContent(
                "Built services in Java and Spring Boot", "We need Java, Docker and Kubernetes");

        assertTrue(result.isAiUnavailable());
        assertTrue(result.getMatchedKeywords().contains("Java"));
        assertTrue(result.getMissingSkills().contains("Docker"));
        assertEquals(0, result.getContentQualityScore());
        assertTrue(service.recommendationsFor(result, "jd").isEmpty());
    }

    @Test
    void theLocalFallbackIsNeverCached() {
        when(client.generateJson(anyString()))
                .thenThrow(new GeminiUnavailableException("HTTP 503 from gemini", null))
                .thenReturn(VALID_JSON);

        assertTrue(service.analyzeContent("resume", "jd").isAiUnavailable());
        GeminiContentAnalysisResponse second = service.analyzeContent("resume", "jd");

        assertEquals(70, second.getKeywordMatchPercent());
        verify(client, times(2)).generateJson(anyString());
    }

    @Test
    void veryLongInputsAreTrimmedBeforeBeingSentToGemini() {
        when(client.generateJson(anyString())).thenReturn(VALID_JSON);

        service.analyzeContent("r".repeat(50_000), "j".repeat(50_000));

        ArgumentCaptor<String> prompt = ArgumentCaptor.forClass(String.class);
        verify(client).generateJson(prompt.capture());
        assertTrue(prompt.getValue().length()
                < GeminiAnalysisService.MAX_RESUME_CHARS + GeminiAnalysisService.MAX_JOB_DESCRIPTION_CHARS + 6_000);
    }

    @Test
    void noMissingSkillsMeansNoRecommendationsAndNoExtraCalls() {
        GeminiContentAnalysisResponse content = new GeminiContentAnalysisResponse();
        content.setMissingSkills(List.of());

        assertEquals(0, service.recommendationsFor(content, "jd").size());
        verify(client, times(0)).generateJson(anyString());
    }
}