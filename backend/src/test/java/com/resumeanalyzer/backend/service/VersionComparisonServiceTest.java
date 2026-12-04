package com.resumeanalyzer.backend.service;

import com.resumeanalyzer.backend.dto.ResumeVersionDetail;
import com.resumeanalyzer.backend.dto.SkillGapResponse;
import com.resumeanalyzer.backend.dto.VersionComparisonResponse;
import com.resumeanalyzer.backend.dto.VersionComparisonResponse.KeywordDiff;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class VersionComparisonServiceTest {

    private final VersionComparisonService service = new VersionComparisonService();

    private SkillGapResponse gap(String skill, boolean resolved) {
        SkillGapResponse g = new SkillGapResponse();
        g.setSkill(skill);
        g.setResolved(resolved);
        return g;
    }

    private ResumeVersionDetail version(String id, String role, int formatting, int keyword, int content,
                                        List<String> matched, List<String> missing, List<SkillGapResponse> gaps) {
        ResumeVersionDetail v = new ResumeVersionDetail();
        v.setId(id);
        v.setVersionName("Version " + id);
        v.setTargetRole(role);
        v.setFormattingScore(formatting);
        v.setFormattingMax(20);
        v.setKeywordMatchScore(keyword);
        v.setKeywordMatchMax(60);
        v.setContentQualityScore(content);
        v.setContentQualityMax(20);
        v.setFinalScore(formatting + keyword + content);
        v.setFinalMax(100);
        v.setMatchedKeywords(matched);
        v.setMissingSkills(missing);
        v.setSkillGaps(gaps);
        return v;
    }

    @Test
    void deltasAreUpdatedMinusBaseline() {
        ResumeVersionDetail before = version("a", "SDE", 14, 30, 10, List.of(), List.of(), List.of());
        ResumeVersionDetail after = version("b", "SDE", 18, 42, 9, List.of(), List.of(), List.of());

        VersionComparisonResponse result = service.compare(before, after);

        assertEquals("Overall", result.metrics().get(0).label());
        assertEquals(54, result.metrics().get(0).baselineScore());
        assertEquals(69, result.metrics().get(0).updatedScore());
        assertEquals(15, result.metrics().get(0).delta());
        assertEquals(4, result.metrics().get(1).delta());   // formatting
        assertEquals(12, result.metrics().get(2).delta());  // keyword match
        assertEquals(-1, result.metrics().get(3).delta());  // content quality (got worse)
    }

    @Test
    void keywordDiffSplitsAddedRemovedAndUnchangedIgnoringCase() {
        KeywordDiff diff = service.diff(
                List.of("Java", "SQL", "Git"),
                List.of("java", "Docker", "Git"));

        assertEquals(List.of("Docker"), diff.added());
        assertEquals(List.of("SQL"), diff.removed());
        assertEquals(List.of("java", "Git"), diff.unchanged());
    }

    @Test
    void nullAndBlankKeywordListsAreHandled() {
        KeywordDiff diff = service.diff(null, java.util.Arrays.asList("Java", " ", null));

        assertEquals(List.of("Java"), diff.added());
        assertTrue(diff.removed().isEmpty());
        assertTrue(diff.unchanged().isEmpty());
    }

    @Test
    void missingSkillsThatDisappearAreReportedAsNoLongerMissing() {
        ResumeVersionDetail before = version("a", "SDE", 18, 30, 10, List.of(), List.of("Docker", "AWS"), List.of());
        ResumeVersionDetail after = version("b", "SDE", 18, 40, 10, List.of(), List.of("AWS", "Kafka"), List.of());

        VersionComparisonResponse result = service.compare(before, after);

        assertEquals(List.of("Kafka"), result.missingSkills().added());
        assertEquals(List.of("Docker"), result.missingSkills().removed());
        assertEquals(List.of("AWS"), result.missingSkills().unchanged());
    }

    @Test
    void sameTargetRoleIgnoresCaseAndNulls() {
        ResumeVersionDetail a = version("a", "SDE", 1, 1, 1, List.of(), List.of(), List.of());
        ResumeVersionDetail b = version("b", " sde ", 1, 1, 1, List.of(), List.of(), List.of());
        ResumeVersionDetail c = version("c", "Data Analyst", 1, 1, 1, List.of(), List.of(), List.of());

        assertTrue(service.compare(a, b).sameTargetRole());
        assertFalse(service.compare(a, c).sameTargetRole());
    }

    @Test
    void skillGapProgressCountsResolvedItemsPerVersion() {
        ResumeVersionDetail before = version("a", "SDE", 1, 1, 1, List.of(), List.of(),
                List.of(gap("Docker", false), gap("AWS", false)));
        ResumeVersionDetail after = version("b", "SDE", 1, 1, 1, List.of(), List.of(),
                List.of(gap("Docker", true), gap("AWS", false), gap("Kafka", true)));

        VersionComparisonResponse.SkillGapProgress progress = service.compare(before, after).skillGapProgress();

        assertEquals(0, progress.baselineResolved());
        assertEquals(2, progress.baselineTotal());
        assertEquals(2, progress.updatedResolved());
        assertEquals(3, progress.updatedTotal());
    }
}
