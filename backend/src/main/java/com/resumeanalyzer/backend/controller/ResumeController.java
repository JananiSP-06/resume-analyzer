package com.resumeanalyzer.backend.controller;

import com.resumeanalyzer.backend.dto.CombinedAnalysisResponse;
import com.resumeanalyzer.backend.dto.FormattingAnalysisResponse;
import com.resumeanalyzer.backend.dto.GeminiContentAnalysisResponse;
import com.resumeanalyzer.backend.dto.ResolveSkillGapRequest;
import com.resumeanalyzer.backend.dto.ResumeVersionDetail;
import com.resumeanalyzer.backend.dto.ResumeVersionSummary;
import com.resumeanalyzer.backend.dto.SkillGapResponse;
import com.resumeanalyzer.backend.dto.SkillRecommendation;
import com.resumeanalyzer.backend.dto.VersionComparisonResponse;
import com.resumeanalyzer.backend.exception.ResumeParsingException;
import com.resumeanalyzer.backend.model.User;
import com.resumeanalyzer.backend.repository.UserRepository;
import com.resumeanalyzer.backend.service.ExtractedPdfData;
import com.resumeanalyzer.backend.service.GeminiAnalysisService;
import com.resumeanalyzer.backend.service.PdfParsingService;
import com.resumeanalyzer.backend.service.RoadmapPdfService;
import com.resumeanalyzer.backend.service.ResumeVersionService;
import com.resumeanalyzer.backend.service.StructuralAnalysisService;
import com.resumeanalyzer.backend.service.UserRateLimiter;
import com.resumeanalyzer.backend.service.VersionComparisonService;
import jakarta.validation.Valid;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

@RestController
@RequestMapping("/api/resumes")
public class ResumeController {

    private static final long MAX_FILE_SIZE_BYTES = 10L * 1024 * 1024; // 10MB, matches application.yml

    private final PdfParsingService pdfParsingService;
    private final StructuralAnalysisService structuralAnalysisService;
    private final GeminiAnalysisService geminiAnalysisService;
    private final ResumeVersionService resumeVersionService;
    private final UserRepository userRepository;
    private final RoadmapPdfService roadmapPdfService;
    private final VersionComparisonService versionComparisonService;
    private final UserRateLimiter userRateLimiter;

    public ResumeController(PdfParsingService pdfParsingService,
                             StructuralAnalysisService structuralAnalysisService,
                             GeminiAnalysisService geminiAnalysisService,
                             ResumeVersionService resumeVersionService,
                             UserRepository userRepository,
                             RoadmapPdfService roadmapPdfService,
                             VersionComparisonService versionComparisonService,
                             UserRateLimiter userRateLimiter) {
        this.pdfParsingService = pdfParsingService;
        this.structuralAnalysisService = structuralAnalysisService;
        this.geminiAnalysisService = geminiAnalysisService;
        this.resumeVersionService = resumeVersionService;
        this.userRepository = userRepository;
        this.roadmapPdfService = roadmapPdfService;
        this.versionComparisonService = versionComparisonService;
        this.userRateLimiter = userRateLimiter;
    }

    /**
     * PHASE 3 endpoint: quick, non-persisted formatting-only check.
     */
    @PostMapping(value = "/parse", consumes = "multipart/form-data")
    public ResponseEntity<FormattingAnalysisResponse> parseResume(@RequestParam("file") MultipartFile file) {
        validateFile(file);
        ExtractedPdfData extracted = pdfParsingService.extract(readBytes(file));
        return ResponseEntity.ok(structuralAnalysisService.analyze(extracted));
    }

    /**
     * PHASE 4 endpoint: quick, non-persisted formatting + Gemini content
     * analysis preview. Useful for trying a job description before
     * committing to a saved version.
     */
    @PostMapping(value = "/analyze", consumes = "multipart/form-data")
    public ResponseEntity<CombinedAnalysisResponse> analyzeResume(
            @RequestParam("file") MultipartFile file,
            @RequestParam("jobDescription") String jobDescription,
            Authentication authentication) {

        validateFile(file);
        requireJobDescription(jobDescription);
        userRateLimiter.check(authentication.getName());

        ExtractedPdfData extracted = pdfParsingService.extract(readBytes(file));
        FormattingAnalysisResponse formatting = structuralAnalysisService.analyze(extracted);
        GeminiContentAnalysisResponse content =
                geminiAnalysisService.analyzeContent(extracted.getText(), jobDescription);

        List<SkillRecommendation> recommendations =
                geminiAnalysisService.recommendationsFor(content, jobDescription);

        return ResponseEntity.ok(new CombinedAnalysisResponse(formatting, content, recommendations));
    }

    /**
     * PHASE 5 endpoint: runs the full pipeline AND persists it — the PDF
     * goes to GridFS, the scores/analysis go into a ResumeVersion document,
     * and each missing skill becomes its own toggleable SkillGap document.
     */
    @PostMapping(value = "/versions", consumes = "multipart/form-data")
    public ResponseEntity<ResumeVersionDetail> saveVersion(
            @RequestParam("file") MultipartFile file,
            @RequestParam("jobDescription") String jobDescription,
            @RequestParam("versionName") String versionName,
            @RequestParam(value = "targetRole", required = false) String targetRole,
            Authentication authentication) {

        validateFile(file);
        requireJobDescription(jobDescription);
        if (versionName == null || versionName.isBlank()) {
            throw new ResumeParsingException("A version name is required (e.g. \"Cisco SDE v2\")");
        }

        userRateLimiter.check(authentication.getName());
        String userId = currentUserId(authentication);
        ResumeVersionDetail detail = resumeVersionService.createVersion(
                userId, readBytes(file), file.getOriginalFilename(), jobDescription, versionName, targetRole);

        return ResponseEntity.ok(detail);
    }

    @GetMapping("/versions")
    public ResponseEntity<List<ResumeVersionSummary>> listVersions(Authentication authentication) {
        return ResponseEntity.ok(resumeVersionService.listVersions(currentUserId(authentication)));
    }

    /**
     * Compares two saved versions: a = baseline, b = updated. Both are loaded
     * through the user-scoped getVersionDetail, so neither can belong to
     * another user. Mapped before /versions/{id}; Spring prefers the literal path.
     */
    @GetMapping("/versions/compare")
    public ResponseEntity<VersionComparisonResponse> compareVersions(
            @RequestParam("a") String baselineId,
            @RequestParam("b") String updatedId,
            Authentication authentication) {

        if (baselineId.equals(updatedId)) {
            throw new ResumeParsingException("Pick two different versions to compare");
        }
        String userId = currentUserId(authentication);
        ResumeVersionDetail baseline = resumeVersionService.getVersionDetail(userId, baselineId);
        ResumeVersionDetail updated = resumeVersionService.getVersionDetail(userId, updatedId);
        return ResponseEntity.ok(versionComparisonService.compare(baseline, updated));
    }

    @GetMapping("/versions/{id}")
    public ResponseEntity<ResumeVersionDetail> getVersion(@PathVariable String id, Authentication authentication) {
        return ResponseEntity.ok(resumeVersionService.getVersionDetail(currentUserId(authentication), id));
    }

    /**
     * Downloadable PDF study roadmap for one saved version. Ownership is
     * enforced by getVersionDetail (scoped to the authenticated user's id).
     */
    @GetMapping("/versions/{id}/roadmap.pdf")
    public ResponseEntity<byte[]> downloadRoadmap(@PathVariable String id, Authentication authentication) {
        ResumeVersionDetail detail = resumeVersionService.getVersionDetail(currentUserId(authentication), id);
        byte[] pdf = roadmapPdfService.generate(detail);

        String safeName = detail.getVersionName() == null ? "roadmap"
                : detail.getVersionName().replaceAll("[^A-Za-z0-9._-]+", "_");
        HttpHeaders headers = new HttpHeaders();
        headers.setContentDisposition(ContentDisposition.attachment()
                .filename(safeName + "-roadmap.pdf", StandardCharsets.UTF_8).build());
        return ResponseEntity.ok()
                .headers(headers)
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdf);
    }

    @PatchMapping("/skill-gaps/{id}")
    public ResponseEntity<SkillGapResponse> resolveSkillGap(
            @PathVariable String id,
            @Valid @RequestBody ResolveSkillGapRequest request,
            Authentication authentication) {

        SkillGapResponse response = resumeVersionService.setSkillGapResolved(
                currentUserId(authentication), id, request.isResolved());
        return ResponseEntity.ok(response);
    }

    private String currentUserId(Authentication authentication) {
        String email = authentication.getName();
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResumeParsingException("Authenticated user not found"));
        return user.getId();
    }

    private byte[] readBytes(MultipartFile file) {
        try {
            return file.getBytes();
        } catch (IOException e) {
            throw new ResumeParsingException("Could not read the uploaded file", e);
        }
    }

    private void requireJobDescription(String jobDescription) {
        if (jobDescription == null || jobDescription.isBlank()) {
            throw new ResumeParsingException("A job description is required for content analysis");
        }
    }

    private void validateFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new ResumeParsingException("No file was uploaded");
        }
        if (file.getSize() > MAX_FILE_SIZE_BYTES) {
            throw new ResumeParsingException("File is too large — maximum size is 10MB");
        }
        String contentType = file.getContentType();
        String filename = file.getOriginalFilename();
        boolean looksLikePdf = ("application/pdf".equals(contentType))
                || (filename != null && filename.toLowerCase().endsWith(".pdf"));
        if (!looksLikePdf) {
            throw new ResumeParsingException("Only PDF files are supported");
        }
    }
}