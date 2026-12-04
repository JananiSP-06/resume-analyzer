package com.resumeanalyzer.backend.service;

import com.resumeanalyzer.backend.dto.ResumeVersionDetail;
import com.resumeanalyzer.backend.dto.SkillGapResponse;
import com.resumeanalyzer.backend.dto.VersionComparisonResponse;
import com.resumeanalyzer.backend.dto.VersionComparisonResponse.KeywordDiff;
import com.resumeanalyzer.backend.dto.VersionComparisonResponse.MetricDelta;
import com.resumeanalyzer.backend.dto.VersionComparisonResponse.SkillGapProgress;
import com.resumeanalyzer.backend.dto.VersionComparisonResponse.VersionRef;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Pure comparison logic between two already-loaded, already user-scoped
 * versions. No database or Gemini access, so it is trivially unit-testable.
 */
@Service
public class VersionComparisonService {

    public VersionComparisonResponse compare(ResumeVersionDetail baseline, ResumeVersionDetail updated) {
        List<MetricDelta> metrics = List.of(
                metric("Overall", baseline.getFinalScore(), updated.getFinalScore(), updated.getFinalMax()),
                metric("Formatting", baseline.getFormattingScore(), updated.getFormattingScore(), updated.getFormattingMax()),
                metric("Keyword match", baseline.getKeywordMatchScore(), updated.getKeywordMatchScore(), updated.getKeywordMatchMax()),
                metric("Content quality", baseline.getContentQualityScore(), updated.getContentQualityScore(), updated.getContentQualityMax()));

        return new VersionComparisonResponse(
                ref(baseline),
                ref(updated),
                sameRole(baseline.getTargetRole(), updated.getTargetRole()),
                metrics,
                diff(baseline.getMatchedKeywords(), updated.getMatchedKeywords()),
                diff(baseline.getMissingSkills(), updated.getMissingSkills()),
                new SkillGapProgress(resolved(baseline), total(baseline), resolved(updated), total(updated)));
    }

    private MetricDelta metric(String label, int baselineScore, int updatedScore, int max) {
        return new MetricDelta(label, baselineScore, updatedScore, max, updatedScore - baselineScore);
    }

    private VersionRef ref(ResumeVersionDetail v) {
        return new VersionRef(v.getId(), v.getVersionName(), v.getTargetRole(),
                v.getFinalScore(), v.getFinalMax(), v.getCreatedAt());
    }

    private boolean sameRole(String a, String b) {
        String x = a == null ? "" : a.trim();
        String y = b == null ? "" : b.trim();
        return x.equalsIgnoreCase(y);
    }

    /** Case-insensitive set difference that keeps each item's original casing and order. */
    KeywordDiff diff(List<String> baselineItems, List<String> updatedItems) {
        Map<String, String> before = index(baselineItems);
        Map<String, String> after = index(updatedItems);

        List<String> added = new ArrayList<>();
        List<String> unchanged = new ArrayList<>();
        for (Map.Entry<String, String> e : after.entrySet()) {
            (before.containsKey(e.getKey()) ? unchanged : added).add(e.getValue());
        }
        List<String> removed = new ArrayList<>();
        for (Map.Entry<String, String> e : before.entrySet()) {
            if (!after.containsKey(e.getKey())) {
                removed.add(e.getValue());
            }
        }
        return new KeywordDiff(added, removed, unchanged);
    }

    private Map<String, String> index(List<String> items) {
        Map<String, String> map = new LinkedHashMap<>();
        if (items != null) {
            for (String item : items) {
                if (item != null && !item.isBlank()) {
                    map.putIfAbsent(item.trim().toLowerCase(Locale.ROOT), item.trim());
                }
            }
        }
        return map;
    }

    private int total(ResumeVersionDetail v) {
        return v.getSkillGaps() == null ? 0 : v.getSkillGaps().size();
    }

    private int resolved(ResumeVersionDetail v) {
        return v.getSkillGaps() == null ? 0
                : (int) v.getSkillGaps().stream().filter(SkillGapResponse::isResolved).count();
    }
}
