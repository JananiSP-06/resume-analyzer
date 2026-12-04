package com.resumeanalyzer.backend.dto;

import java.time.Instant;
import java.util.List;

/**
 * Result of comparing two saved resume versions. "baseline" is the version
 * being compared FROM and "updated" the one compared TO, so every delta is
 * updated minus baseline (positive = improvement).
 */
public record VersionComparisonResponse(
        VersionRef baseline,
        VersionRef updated,
        boolean sameTargetRole,
        List<MetricDelta> metrics,
        KeywordDiff matchedKeywords,
        KeywordDiff missingSkills,
        SkillGapProgress skillGapProgress) {

    public record VersionRef(String id, String versionName, String targetRole,
                             int finalScore, int finalMax, Instant createdAt) {
    }

    public record MetricDelta(String label, int baselineScore, int updatedScore, int max, int delta) {
    }

    /**
     * Set difference between the same list on the two versions (case-insensitive).
     * added = only in updated, removed = only in baseline, unchanged = in both.
     */
    public record KeywordDiff(List<String> added, List<String> removed, List<String> unchanged) {
    }

    public record SkillGapProgress(int baselineResolved, int baselineTotal,
                                   int updatedResolved, int updatedTotal) {
    }
}
