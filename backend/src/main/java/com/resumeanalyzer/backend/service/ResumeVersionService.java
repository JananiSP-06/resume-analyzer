package com.resumeanalyzer.backend.service;

import com.resumeanalyzer.backend.dto.*;
import com.resumeanalyzer.backend.exception.GeminiUnavailableException;
import com.resumeanalyzer.backend.exception.ResumeParsingException;
import com.resumeanalyzer.backend.model.ResumeVersion;
import com.resumeanalyzer.backend.model.SkillGap;
import com.resumeanalyzer.backend.repository.ResumeVersionRepository;
import com.resumeanalyzer.backend.repository.SkillGapRepository;
import org.bson.types.ObjectId;
import org.springframework.data.mongodb.gridfs.GridFsTemplate;
import org.springframework.stereotype.Service;

import java.io.ByteArrayInputStream;
import java.time.Instant;
import java.util.List;

@Service
public class ResumeVersionService {

    private final PdfParsingService pdfParsingService;
    private final StructuralAnalysisService structuralAnalysisService;
    private final GeminiAnalysisService geminiAnalysisService;
    private final ScoringService scoringService;
    private final ResumeVersionRepository resumeVersionRepository;
    private final SkillGapRepository skillGapRepository;
    private final GridFsTemplate gridFsTemplate;

    public ResumeVersionService(PdfParsingService pdfParsingService,
                                 StructuralAnalysisService structuralAnalysisService,
                                 GeminiAnalysisService geminiAnalysisService,
                                 ScoringService scoringService,
                                 ResumeVersionRepository resumeVersionRepository,
                                 SkillGapRepository skillGapRepository,
                                 GridFsTemplate gridFsTemplate) {
        this.pdfParsingService = pdfParsingService;
        this.structuralAnalysisService = structuralAnalysisService;
        this.geminiAnalysisService = geminiAnalysisService;
        this.scoringService = scoringService;
        this.resumeVersionRepository = resumeVersionRepository;
        this.skillGapRepository = skillGapRepository;
        this.gridFsTemplate = gridFsTemplate;
    }

    /**
     * Runs the full blueprint pipeline (Steps 3-7) and persists the result.
     */
    public ResumeVersionDetail createVersion(String userId, byte[] fileBytes, String originalFilename,
                                              String jobDescription, String versionName, String targetRole) {

        ExtractedPdfData extracted = pdfParsingService.extract(fileBytes);
        FormattingAnalysisResponse formatting = structuralAnalysisService.analyze(extracted);
        GeminiContentAnalysisResponse content =
                geminiAnalysisService.analyzeContent(extracted.getText(), jobDescription);
        if (content.isAiUnavailable()) {
            // Never persist the rough local estimate as if it were a real analysis.
            throw new GeminiUnavailableException(
                    "Gemini is under heavy demand right now, so this version was not saved. "
                            + "Please try again in a minute.", null);
        }
        ScoreBreakdown score = scoringService.combine(formatting, content);

        List<SkillRecommendation> recommendations =
                geminiAnalysisService.recommendationsFor(content, jobDescription);

        String fileId = storeFile(fileBytes, originalFilename);

        ResumeVersion version = buildVersion(userId, fileId, originalFilename, jobDescription,
                versionName, targetRole, formatting, content, score, extracted.getText());
        resumeVersionRepository.save(version);

        List<SkillGap> savedGaps = saveSkillGaps(userId, version.getId(), recommendations);

        return toDetail(version, savedGaps);
    }

    public List<ResumeVersionSummary> listVersions(String userId) {
        return resumeVersionRepository.findByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(v -> new ResumeVersionSummary(v.getId(), v.getVersionName(), v.getTargetRole(),
                        v.getFinalScore(), v.getFinalMax(), v.getCreatedAt()))
                .toList();
    }

    public ResumeVersionDetail getVersionDetail(String userId, String versionId) {
        ResumeVersion version = resumeVersionRepository.findByIdAndUserId(versionId, userId)
                .orElseThrow(() -> new ResumeParsingException("Resume version not found"));
        List<SkillGap> gaps = skillGapRepository.findByResumeVersionId(versionId);
        return toDetail(version, gaps);
    }

    public SkillGapResponse setSkillGapResolved(String userId, String skillGapId, boolean resolved) {
        SkillGap gap = skillGapRepository.findByIdAndUserId(skillGapId, userId)
                .orElseThrow(() -> new ResumeParsingException("Skill gap not found"));
        gap.setResolved(resolved);
        skillGapRepository.save(gap);
        return toSkillGapResponse(gap);
    }

    private String storeFile(byte[] fileBytes, String filename) {
        ObjectId id = gridFsTemplate.store(new ByteArrayInputStream(fileBytes), filename, "application/pdf");
        return id.toHexString();
    }

    private ResumeVersion buildVersion(String userId, String fileId, String originalFilename, String jobDescription,
                                        String versionName, String targetRole,
                                        FormattingAnalysisResponse formatting, GeminiContentAnalysisResponse content,
                                        ScoreBreakdown score, String extractedText) {
        ResumeVersion version = new ResumeVersion();
        version.setUserId(userId);
        version.setVersionName(versionName);
        version.setTargetRole(targetRole);
        version.setFileId(fileId);
        version.setOriginalFilename(originalFilename);
        version.setExtractedText(extractedText);
        version.setJobDescription(jobDescription);

        version.setFormattingScore(formatting.getFormattingScore());
        version.setFormattingMax(formatting.getFormattingMax());
        version.setFormattingIssues(formatting.getIssues());
        version.setMissingSections(formatting.getMissingSections());
        version.setMultiColumnDetected(formatting.isMultiColumnDetected());
        version.setEmbeddedImagesDetected(formatting.isEmbeddedImagesDetected());
        version.setPageCount(formatting.getPageCount());
        version.setWordCount(formatting.getWordCount());

        version.setKeywordMatchPercent(content.getKeywordMatchPercent());
        version.setKeywordMatchScore(score.getKeywordMatchScore());
        version.setKeywordMatchMax(score.getKeywordMatchMax());
        version.setContentQualityScore(score.getContentQualityScore());
        version.setContentQualityMax(score.getContentQualityMax());
        version.setMatchedKeywords(content.getMatchedKeywords());
        version.setMissingSkills(content.getMissingSkills());
        version.setWeakBullets(content.getWeakBullets());
        version.setOverallImpression(content.getOverallImpression());

        version.setFinalScore(score.getFinalScore());
        version.setFinalMax(score.getFinalMax());

        version.setCreatedAt(Instant.now());
        return version;
    }

    private List<SkillGap> saveSkillGaps(String userId, String versionId, List<SkillRecommendation> recommendations) {
        List<SkillGap> gaps = recommendations.stream().map(rec -> {
            SkillGap gap = new SkillGap();
            gap.setUserId(userId);
            gap.setResumeVersionId(versionId);
            gap.setSkill(rec.getSkill());
            gap.setYoutubeSearchQuery(rec.getYoutubeSearchQuery());
            gap.setCourseSuggestion(rec.getCourseSuggestion());
            gap.setMiniProjectIdea(rec.getMiniProjectIdea());
            gap.setEstimatedLearningTime(rec.getEstimatedLearningTime());
            gap.setResolved(false);
            gap.setCreatedAt(Instant.now());
            return gap;
        }).toList();

        return gaps.isEmpty() ? gaps : skillGapRepository.saveAll(gaps);
    }

    private ResumeVersionDetail toDetail(ResumeVersion v, List<SkillGap> gaps) {
        ResumeVersionDetail d = new ResumeVersionDetail();
        d.setId(v.getId());
        d.setVersionName(v.getVersionName());
        d.setTargetRole(v.getTargetRole());
        d.setOriginalFilename(v.getOriginalFilename());

        d.setFormattingScore(v.getFormattingScore());
        d.setFormattingMax(v.getFormattingMax());
        d.setFormattingIssues(v.getFormattingIssues());
        d.setMissingSections(v.getMissingSections());
        d.setMultiColumnDetected(v.isMultiColumnDetected());
        d.setEmbeddedImagesDetected(v.isEmbeddedImagesDetected());
        d.setPageCount(v.getPageCount());
        d.setWordCount(v.getWordCount());

        d.setKeywordMatchPercent(v.getKeywordMatchPercent());
        d.setKeywordMatchScore(v.getKeywordMatchScore());
        d.setKeywordMatchMax(v.getKeywordMatchMax());
        d.setContentQualityScore(v.getContentQualityScore());
        d.setContentQualityMax(v.getContentQualityMax());
        d.setMatchedKeywords(v.getMatchedKeywords());
        d.setMissingSkills(v.getMissingSkills());
        d.setWeakBullets(v.getWeakBullets());
        d.setOverallImpression(v.getOverallImpression());

        d.setFinalScore(v.getFinalScore());
        d.setFinalMax(v.getFinalMax());
        d.setCreatedAt(v.getCreatedAt());

        d.setSkillGaps(gaps.stream().map(this::toSkillGapResponse).toList());
        return d;
    }

    private SkillGapResponse toSkillGapResponse(SkillGap gap) {
        SkillGapResponse r = new SkillGapResponse();
        r.setId(gap.getId());
        r.setSkill(gap.getSkill());
        r.setYoutubeSearchQuery(gap.getYoutubeSearchQuery());
        r.setCourseSuggestion(gap.getCourseSuggestion());
        r.setMiniProjectIdea(gap.getMiniProjectIdea());
        r.setEstimatedLearningTime(gap.getEstimatedLearningTime());
        r.setResolved(gap.isResolved());
        return r;
    }
}