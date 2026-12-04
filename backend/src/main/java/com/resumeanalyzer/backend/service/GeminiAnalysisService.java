package com.resumeanalyzer.backend.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.resumeanalyzer.backend.dto.GeminiContentAnalysisResponse;
import com.resumeanalyzer.backend.dto.SkillRecommendation;
import com.resumeanalyzer.backend.exception.GeminiApiException;
import com.resumeanalyzer.backend.exception.GeminiUnavailableException;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
public class GeminiAnalysisService {

    // Trimming the input keeps every request smaller and faster, which also makes
    // timeouts and "high demand" failures less likely. Resumes are rarely longer
    // than ~12k characters and a job description rarely needs more than ~6k.
    static final int MAX_RESUME_CHARS = 12_000;
    static final int MAX_JOB_DESCRIPTION_CHARS = 6_000;

    // One recommendation per missing skill, so missingSkills is capped to the same number.
    // Asking for 6 instead of 4 costs only a few more output tokens - never an extra request.
    static final int MAX_SKILL_RECOMMENDATIONS = 6;

    private final GeminiClient geminiClient;
    private final ObjectMapper objectMapper;
    private final GeminiResponseCache cache;
    private final LocalKeywordAnalyzer localKeywordAnalyzer = new LocalKeywordAnalyzer();

    public GeminiAnalysisService(GeminiClient geminiClient, ObjectMapper objectMapper,
                                 GeminiResponseCache cache) {
        this.geminiClient = geminiClient;
        this.objectMapper = objectMapper;
        this.cache = cache;
    }

    /**
     * Sends parsed resume text + JD to Gemini in ONE request, asking for keyword
     * match %, missing skills, weak bullets AND a learning recommendation for each
     * missing skill (course, YouTube search, mini-project, time estimate).
     *
     * If every Gemini model is overloaded or unavailable, this does not fail: it
     * returns a rough keyword-only estimate computed locally, flagged with
     * aiUnavailable = true so callers can tell the user and refuse to persist it.
     */
    public GeminiContentAnalysisResponse analyzeContent(String resumeText, String jobDescription) {
        String resume = truncate(resumeText, MAX_RESUME_CHARS);
        String jd = truncate(jobDescription, MAX_JOB_DESCRIPTION_CHARS);

        String prompt = buildContentAnalysisPrompt(resume, jd);
        String key = GeminiResponseCache.keyFor(prompt);
        Optional<String> cached = cache.get(key);

        String json;
        if (cached.isPresent()) {
            json = cached.get();
        } else {
            try {
                json = geminiClient.generateJson(prompt);
            } catch (GeminiUnavailableException e) {
                return localKeywordAnalyzer.analyze(resume, jd);
            }
        }

        try {
            GeminiContentAnalysisResponse parsed = objectMapper.readValue(json, GeminiContentAnalysisResponse.class);
            if (cached.isEmpty()) {
                cache.put(key, json); // only cache replies that actually parsed
            }
            return parsed;
        } catch (Exception e) {
            throw new GeminiApiException("Gemini's content analysis response wasn't valid JSON: " + json, e);
        }
    }

    /**
     * Skill recommendations for a content analysis. They arrive inside the same
     * Gemini response as the analysis, so this never makes another API call.
     * If the model left them out (or the analysis came from the local fallback),
     * the result is simply empty.
     */
    public List<SkillRecommendation> recommendationsFor(GeminiContentAnalysisResponse content,
                                                        String jobDescription) {
        if (content.isAiUnavailable()) {
            return List.of();
        }
        List<String> missing = content.getMissingSkills();
        List<SkillRecommendation> embedded = content.getSkillRecommendations();
        if (missing == null || missing.isEmpty() || embedded == null || embedded.isEmpty()) {
            return List.of();
        }

        List<SkillRecommendation> result = new ArrayList<>();
        for (int i = 0; i < embedded.size() && result.size() < MAX_SKILL_RECOMMENDATIONS; i++) {
            SkillRecommendation rec = embedded.get(i);
            if (rec == null) {
                continue;
            }
            if (rec.getSkill() == null || rec.getSkill().isBlank()) {
                if (i >= missing.size()) {
                    continue;
                }
                rec.setSkill(missing.get(i));
            }
            fillBlankFields(rec);
            result.add(rec);
        }
        return result;
    }

    /** The frontend builds links from these fields, so never let a null reach it. */
    private void fillBlankFields(SkillRecommendation rec) {
        String skill = rec.getSkill();
        if (rec.getYoutubeSearchQuery() == null || rec.getYoutubeSearchQuery().isBlank()) {
            rec.setYoutubeSearchQuery(skill + " tutorial for beginners");
        }
        if (rec.getCourseSuggestion() == null || rec.getCourseSuggestion().isBlank()) {
            rec.setCourseSuggestion("Udemy: " + skill + " course");
        }
        if (rec.getMiniProjectIdea() == null) {
            rec.setMiniProjectIdea("");
        }
        if (rec.getEstimatedLearningTime() == null) {
            rec.setEstimatedLearningTime("");
        }
    }

    private static String truncate(String text, int maxChars) {
        if (text == null) {
            return "";
        }
        return text.length() <= maxChars ? text : text.substring(0, maxChars);
    }

    private String buildContentAnalysisPrompt(String resumeText, String jobDescription) {
        return """
                You are an ATS (Applicant Tracking System) and resume-review assistant.
                Compare the RESUME below against the JOB DESCRIPTION below.

                Respond with ONLY a JSON object (no markdown fences, no preamble) with this exact shape:
                {
                  "keywordMatchPercent": <integer 0-100, how well resume keywords match the JD>,
                  "contentQualityScore": <integer 0-20, judged on clarity, use of metrics/impact,
                    and relevance of bullet points to the target role — not keyword matching>,
                  "matchedKeywords": [<strings — keywords/skills from the JD found in the resume>],
                  "missingSkills": [<strings — important skills/keywords in the JD but absent from the resume>],
                  "weakBullets": [
                    {
                      "original": <string — a vague or weak bullet point copied from the resume>,
                      "suggestion": <string — a stronger rewrite that improves clarity, structure,
                        and impact of what the candidate ALREADY did>,
                      "reason": <string — one sentence on why the original is weak>
                    }
                  ],
                  "overallImpression": <string — 2-3 sentence honest summary of fit for this role>,
                  "skillRecommendations": [
                    {
                      "skill": <string — one entry of missingSkills, same order>,
                      "youtubeSearchQuery": <string — a good search query to find a solid tutorial on this skill>,
                      "courseSuggestion": <string — a specific course, prefixed with its platform, choosing
                        ONLY from Udemy, Coursera, or NPTEL — e.g. "Udemy: The Complete React Developer
                        Course" or "Coursera: Machine Learning by Andrew Ng" or "NPTEL: Cloud Computing">,
                      "miniProjectIdea": <string — one concrete, buildable mini-project that would
                        demonstrate this skill on a resume>,
                      "estimatedLearningTime": <string — rough estimate, e.g. "1-2 weeks" or "20-30 hours">
                    }
                  ]
                }

                CRITICAL RULE for weakBullets: only rephrase, restructure, or quantify what the
                original bullet already describes. NEVER introduce a tool, technology, skill,
                metric, or achievement that the candidate did not already state somewhere in the
                resume. Do not fabricate numbers, outcomes, or technologies to make a bullet sound
                stronger — if the original doesn't mention a metric, improve clarity and phrasing
                instead of inventing one. missingSkills is the only place absent skills belong;
                weakBullets must stay strictly truthful to the resume as written.

                skillRecommendations must contain exactly one entry for each entry of missingSkills,
                in the same order. Do not invent a URL - only name the course and platform; the
                frontend builds the real link.

                Limit weakBullets to at most 5 of the weakest bullets. Limit missingSkills to at most %d,
                ordered by importance to the role. Be specific and honest, not generically positive.

                RESUME:
                %s

                JOB DESCRIPTION:
                %s
                """.formatted(MAX_SKILL_RECOMMENDATIONS, resumeText, jobDescription);
    }
}
