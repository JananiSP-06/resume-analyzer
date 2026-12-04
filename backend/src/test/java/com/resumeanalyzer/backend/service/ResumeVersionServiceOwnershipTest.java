package com.resumeanalyzer.backend.service;

import com.resumeanalyzer.backend.dto.FormattingAnalysisResponse;
import com.resumeanalyzer.backend.dto.GeminiContentAnalysisResponse;
import com.resumeanalyzer.backend.exception.GeminiUnavailableException;
import com.resumeanalyzer.backend.exception.ResumeParsingException;
import com.resumeanalyzer.backend.repository.ResumeVersionRepository;
import com.resumeanalyzer.backend.repository.SkillGapRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.mongodb.gridfs.GridFsTemplate;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

/**
 * Proves that every read/write of a saved version is scoped to the calling
 * user's id, so user B can never reach user A's data by guessing an id.
 * Uses mocked repositories - no MongoDB needed.
 */
class ResumeVersionServiceOwnershipTest {

    private ResumeVersionRepository versionRepository;
    private SkillGapRepository skillGapRepository;
    private ResumeVersionService service;
    private PdfParsingService pdfParsingService;
    private StructuralAnalysisService structuralAnalysisService;
    private GeminiAnalysisService geminiAnalysisService;
    private GridFsTemplate gridFsTemplate;

    @BeforeEach
    void setUp() {
        versionRepository = mock(ResumeVersionRepository.class);
        skillGapRepository = mock(SkillGapRepository.class);
        pdfParsingService = mock(PdfParsingService.class);
        structuralAnalysisService = mock(StructuralAnalysisService.class);
        geminiAnalysisService = mock(GeminiAnalysisService.class);
        gridFsTemplate = mock(GridFsTemplate.class);
        service = new ResumeVersionService(
                pdfParsingService,
                structuralAnalysisService,
                geminiAnalysisService,
                mock(ScoringService.class),
                versionRepository,
                skillGapRepository,
                gridFsTemplate);
    }

    @Test
    void anotherUsersVersionLooksLikeItDoesNotExist() {
        when(versionRepository.findByIdAndUserId("version-1", "userB")).thenReturn(Optional.empty());

        assertThrows(ResumeParsingException.class, () -> service.getVersionDetail("userB", "version-1"));

        verify(versionRepository).findByIdAndUserId("version-1", "userB");
        verifyNoInteractions(skillGapRepository);
    }

    @Test
    void anotherUsersSkillGapCannotBeToggled() {
        when(skillGapRepository.findByIdAndUserId("gap-1", "userB")).thenReturn(Optional.empty());

        assertThrows(ResumeParsingException.class, () -> service.setSkillGapResolved("userB", "gap-1", true));

        verify(skillGapRepository).findByIdAndUserId("gap-1", "userB");
        verify(skillGapRepository, never()).save(any());
    }

    @Test
    void listingOnlyQueriesTheCallingUsersVersions() {
        when(versionRepository.findByUserIdOrderByCreatedAtDesc("userA")).thenReturn(List.of());

        assertTrue(service.listVersions("userA").isEmpty());

        verify(versionRepository).findByUserIdOrderByCreatedAtDesc("userA");
        verifyNoMoreInteractions(versionRepository);
    }

    @Test
    void aLocalFallbackEstimateIsNeverSavedAsAVersion() {
        ExtractedPdfData extracted = mock(ExtractedPdfData.class);
        when(extracted.getText()).thenReturn("resume text");
        when(pdfParsingService.extract(any())).thenReturn(extracted);
        when(structuralAnalysisService.analyze(extracted)).thenReturn(new FormattingAnalysisResponse());
        GeminiContentAnalysisResponse degraded = new GeminiContentAnalysisResponse();
        degraded.setAiUnavailable(true);
        when(geminiAnalysisService.analyzeContent("resume text", "jd")).thenReturn(degraded);

        assertThrows(GeminiUnavailableException.class,
                () -> service.createVersion("userA", new byte[]{1}, "cv.pdf", "jd", "v1", null));

        verifyNoInteractions(gridFsTemplate);
        verify(versionRepository, never()).save(any());
    }
}
