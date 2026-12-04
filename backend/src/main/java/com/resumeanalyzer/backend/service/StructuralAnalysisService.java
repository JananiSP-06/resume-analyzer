package com.resumeanalyzer.backend.service;

import com.resumeanalyzer.backend.dto.FormattingAnalysisResponse;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
public class StructuralAnalysisService {

    private static final int MAX_FORMATTING_SCORE = 20;

    // Standard resume sections we expect to find, and the header keywords
    // that count as evidence the section is present.
    private static final Map<String, List<String>> EXPECTED_SECTIONS = new LinkedHashMap<>();
    static {
        EXPECTED_SECTIONS.put("Experience", List.of("experience", "work history", "employment"));
        EXPECTED_SECTIONS.put("Education", List.of("education", "academic"));
        EXPECTED_SECTIONS.put("Skills", List.of("skills", "technical skills", "competencies"));
    }

    private static final int MAX_REASONABLE_FONTS = 3;
    private static final float COLUMN_GAP_THRESHOLD_PT = 150f;
    private static final float CLUSTER_BUCKET_PT = 15f;
    private static final double CLUSTER_MIN_SHARE = 0.15;

    public FormattingAnalysisResponse analyze(ExtractedPdfData data) {
        FormattingAnalysisResponse response = new FormattingAnalysisResponse();
        List<String> issues = new ArrayList<>();

        int score = MAX_FORMATTING_SCORE;

        response.setPageCount(data.getPageCount());
        response.setWordCount(countWords(data.getText()));
        response.setDistinctFontCount(data.getFontNames().size());

        // --- Multi-column layout check ---
        boolean multiColumn = detectMultiColumn(data.getLineStartXs());
        response.setMultiColumnDetected(multiColumn);
        if (multiColumn) {
            score -= 6;
            issues.add("Multi-column layout detected — many ATS parsers read left-to-right across "
                    + "columns and will scramble your content. A single-column layout is safest.");
        }

        // --- Embedded images / graphics check ---
        boolean hasImages = data.getEmbeddedImageCount() > 0;
        response.setEmbeddedImagesDetected(hasImages);
        if (hasImages) {
            score -= 4;
            issues.add("Embedded image(s) detected (e.g. a photo, icon set, or logo). ATS systems "
                    + "can't read text inside images — anything conveyed only visually is invisible to them.");
        }

        // --- Font consistency check ---
        if (data.getFontNames().size() > MAX_REASONABLE_FONTS) {
            score -= 4;
            issues.add(String.format(Locale.US,
                    "%d different fonts detected — resumes with more than %d fonts often render "
                            + "inconsistently across ATS parsers and look unpolished to recruiters.",
                    data.getFontNames().size(), MAX_REASONABLE_FONTS));
        }

        // --- Missing standard sections ---
        List<String> missing = findMissingSections(data.getText());
        response.setMissingSections(missing);
        if (!missing.isEmpty()) {
            score -= 2 * missing.size();
            issues.add("Missing standard section header(s): " + String.join(", ", missing)
                    + ". ATS systems and recruiters both look for these explicit headings.");
        }

        // --- Page count sanity check ---
        if (data.getPageCount() > 2) {
            score -= 2;
            issues.add("Resume is " + data.getPageCount() + " pages — for most early-career roles, "
                    + "1–2 pages is the expected length.");
        }

        response.setFormattingScore(Math.max(score, 0));
        response.setFormattingMax(MAX_FORMATTING_SCORE);
        response.setIssues(issues);

        return response;
    }

    private int countWords(String text) {
        if (text == null || text.isBlank()) return 0;
        return text.trim().split("\\s+").length;
    }

    private List<String> findMissingSections(String text) {
        String lower = text == null ? "" : text.toLowerCase(Locale.US);
        List<String> missing = new ArrayList<>();

        for (Map.Entry<String, List<String>> entry : EXPECTED_SECTIONS.entrySet()) {
            boolean found = entry.getValue().stream().anyMatch(lower::contains);
            if (!found) {
                missing.add(entry.getKey());
            }
        }
        return missing;
    }

    /**
     * Heuristic: bucket every line's starting X-coordinate into ~15pt bins.
     * If two or more distinct bins each contain a meaningful share of all
     * lines and are far apart, the page is very likely laid out in columns
     * rather than one continuous flow.
     */
    private boolean detectMultiColumn(List<Float> lineStartXs) {
        if (lineStartXs == null || lineStartXs.size() < 10) return false;

        Map<Integer, Integer> buckets = new LinkedHashMap<>();
        for (float x : lineStartXs) {
            int bucket = Math.round(x / CLUSTER_BUCKET_PT);
            buckets.merge(bucket, 1, Integer::sum);
        }

        List<Integer> significantBuckets = new ArrayList<>();
        int total = lineStartXs.size();
        for (Map.Entry<Integer, Integer> entry : buckets.entrySet()) {
            if ((double) entry.getValue() / total >= CLUSTER_MIN_SHARE) {
                significantBuckets.add(entry.getKey());
            }
        }

        if (significantBuckets.size() < 2) return false;

        significantBuckets.sort(Integer::compareTo);
        float minX = significantBuckets.get(0) * CLUSTER_BUCKET_PT;
        float maxX = significantBuckets.get(significantBuckets.size() - 1) * CLUSTER_BUCKET_PT;

        return (maxX - minX) >= COLUMN_GAP_THRESHOLD_PT;
    }
}
