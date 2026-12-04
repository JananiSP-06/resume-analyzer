package com.resumeanalyzer.backend.service;

import com.itextpdf.io.font.constants.StandardFonts;
import com.itextpdf.kernel.colors.ColorConstants;
import com.itextpdf.kernel.colors.DeviceRgb;
import com.itextpdf.kernel.font.PdfFont;
import com.itextpdf.kernel.font.PdfFontFactory;
import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfWriter;
import com.itextpdf.kernel.pdf.action.PdfAction;
import com.itextpdf.layout.Document;
import com.itextpdf.layout.borders.SolidBorder;
import com.itextpdf.layout.element.Cell;
import com.itextpdf.layout.element.Paragraph;
import com.itextpdf.layout.element.Table;
import com.itextpdf.layout.element.Text;
import com.itextpdf.layout.properties.TextAlignment;
import com.itextpdf.layout.properties.UnitValue;
import com.resumeanalyzer.backend.dto.ResumeVersionDetail;
import com.resumeanalyzer.backend.dto.SkillGapResponse;
import com.resumeanalyzer.backend.exception.ResumeParsingException;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Renders a saved resume version's skill-gap study plan as a PDF.
 *
 * Pure rendering: it takes the already-persisted, user-scoped
 * {@link ResumeVersionDetail}, so no extra DB or Gemini call is made and the
 * ownership check stays in ResumeVersionService.getVersionDetail().
 */
@Service
public class RoadmapPdfService {

    private static final DeviceRgb ACCENT = new DeviceRgb(0x2F, 0x4F, 0xD8);
    private static final DeviceRgb MUTED = new DeviceRgb(0x6B, 0x72, 0x80);
    private static final DeviceRgb DONE_BG = new DeviceRgb(0xEC, 0xFD, 0xF3);
    private static final DeviceRgb LINK = new DeviceRgb(0x1D, 0x4E, 0xD8);

    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("d MMM yyyy").withZone(ZoneId.systemDefault());

    public byte[] generate(ResumeVersionDetail version) {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            PdfDocument pdf = new PdfDocument(new PdfWriter(out));
            try (Document doc = new Document(pdf)) {
                doc.setMargins(40, 40, 40, 40);
                PdfFont regular = PdfFontFactory.createFont(StandardFonts.HELVETICA);
                PdfFont bold = PdfFontFactory.createFont(StandardFonts.HELVETICA_BOLD);
                doc.setFont(regular).setFontSize(10.5f);

                addHeader(doc, version, bold);
                addScoreSummary(doc, version, bold);

                List<SkillGapResponse> gaps = version.getSkillGaps() == null
                        ? List.of() : version.getSkillGaps();
                addProgress(doc, gaps, bold);

                if (gaps.isEmpty()) {
                    doc.add(new Paragraph("No skill gaps were found for this version - "
                            + "nothing to add to your study roadmap.").setFontColor(MUTED));
                } else {
                    int n = 1;
                    for (SkillGapResponse gap : gaps) {
                        addSkillCard(doc, gap, n++, bold);
                    }
                }
            }
            return out.toByteArray();
        } catch (Exception e) {
            throw new ResumeParsingException("Could not generate the roadmap PDF", e);
        }
    }

    private void addHeader(Document doc, ResumeVersionDetail v, PdfFont bold) {
        doc.add(new Paragraph("Skill Gap Study Roadmap")
                .setFont(bold).setFontSize(22).setFontColor(ACCENT).setMarginBottom(2));

        StringBuilder sub = new StringBuilder(clean(v.getVersionName()));
        if (notBlank(v.getTargetRole())) {
            sub.append("  |  Target role: ").append(clean(v.getTargetRole()));
        }
        doc.add(new Paragraph(sub.toString()).setFont(bold).setFontSize(12).setMarginBottom(2));

        String meta = "Resume: " + clean(v.getOriginalFilename());
        if (v.getCreatedAt() != null) {
            meta += "  |  Analysed on " + DATE_FORMAT.format(v.getCreatedAt());
        }
        doc.add(new Paragraph(meta).setFontColor(MUTED).setFontSize(9).setMarginBottom(12));
    }

    private void addScoreSummary(Document doc, ResumeVersionDetail v, PdfFont bold) {
        Table table = new Table(UnitValue.createPercentArray(new float[]{1, 1, 1, 1}))
                .useAllAvailableWidth().setMarginBottom(14);
        table.addCell(scoreCell("Overall", v.getFinalScore(), v.getFinalMax(), bold));
        table.addCell(scoreCell("Formatting", v.getFormattingScore(), v.getFormattingMax(), bold));
        table.addCell(scoreCell("Keyword match", v.getKeywordMatchScore(), v.getKeywordMatchMax(), bold));
        table.addCell(scoreCell("Content quality", v.getContentQualityScore(), v.getContentQualityMax(), bold));
        doc.add(table);
    }

    private Cell scoreCell(String label, int score, int max, PdfFont bold) {
        Cell cell = new Cell().setBorder(new SolidBorder(ColorConstants.LIGHT_GRAY, 0.75f))
                .setPadding(8).setTextAlignment(TextAlignment.CENTER);
        cell.add(new Paragraph(score + " / " + max).setFont(bold).setFontSize(14).setMargin(0));
        cell.add(new Paragraph(label).setFontSize(8.5f).setFontColor(MUTED).setMargin(0));
        return cell;
    }

    private void addProgress(Document doc, List<SkillGapResponse> gaps, PdfFont bold) {
        long resolved = gaps.stream().filter(SkillGapResponse::isResolved).count();
        doc.add(new Paragraph("Skills to learn")
                .setFont(bold).setFontSize(14).setMarginBottom(2));
        doc.add(new Paragraph(resolved + " of " + gaps.size() + " resolved")
                .setFontColor(MUTED).setFontSize(9).setMarginBottom(8));
    }

    private void addSkillCard(Document doc, SkillGapResponse gap, int number, PdfFont bold) {
        boolean done = gap.isResolved();

        Table card = new Table(UnitValue.createPercentArray(new float[]{1}))
                .useAllAvailableWidth().setMarginBottom(10).setKeepTogether(true);
        Cell cell = new Cell()
                .setBorder(new SolidBorder(ColorConstants.LIGHT_GRAY, 0.75f))
                .setPadding(10);
        if (done) {
            cell.setBackgroundColor(DONE_BG);
        }

        // Checkbox glyphs aren't in the standard Helvetica font, so use plain text.
        Paragraph title = new Paragraph()
                .add(new Text(done ? "[x] " : "[ ] ").setFont(bold))
                .add(new Text(number + ". " + clean(gap.getSkill())).setFont(bold).setFontSize(12))
                .setMarginBottom(4);
        if (done) {
            title.add(new Text("   (resolved)").setFontColor(MUTED).setFontSize(9));
        }
        cell.add(title);

        if (notBlank(gap.getEstimatedLearningTime())) {
            cell.add(labelled("Estimated time", gap.getEstimatedLearningTime(), bold));
        }
        if (notBlank(gap.getMiniProjectIdea())) {
            cell.add(labelled("Mini-project", gap.getMiniProjectIdea(), bold));
        }
        if (notBlank(gap.getCourseSuggestion())) {
            cell.add(linkLine("Course", gap.getCourseSuggestion(),
                    courseSearchUrl(gap.getCourseSuggestion()), bold));
        }
        if (notBlank(gap.getYoutubeSearchQuery())) {
            cell.add(linkLine("YouTube", gap.getYoutubeSearchQuery(),
                    "https://www.youtube.com/results?search_query=" + encode(gap.getYoutubeSearchQuery()),
                    bold));
        }

        card.addCell(cell);
        doc.add(card);
    }

    private Paragraph labelled(String label, String value, PdfFont bold) {
        return new Paragraph()
                .add(new Text(label + ": ").setFont(bold))
                .add(new Text(clean(value)))
                .setMarginTop(0).setMarginBottom(3);
    }

    private Paragraph linkLine(String label, String text, String url, PdfFont bold) {
        Text link = new Text(clean(text)).setFontColor(LINK).setUnderline();
        link.setAction(PdfAction.createURI(url));
        return new Paragraph()
                .add(new Text(label + ": ").setFont(bold))
                .add(link)
                .setMarginTop(0).setMarginBottom(3);
    }

    /** Mirrors frontend/src/utils/links.js so the PDF links match the web app's. */
    static String courseSearchUrl(String courseSuggestion) {
        String platform = courseSuggestion;
        String courseName = courseSuggestion;
        int colon = courseSuggestion.indexOf(':');
        if (colon >= 0) {
            platform = courseSuggestion.substring(0, colon);
            courseName = courseSuggestion.substring(colon + 1).trim();
        }
        String q = encode(courseName);
        switch (platform.trim().toLowerCase()) {
            case "udemy":
                return "https://www.udemy.com/courses/search/?q=" + q;
            case "coursera":
                return "https://www.coursera.org/search?query=" + q;
            case "nptel":
                return "https://onlinecourses.nptel.ac.in/explorer?searchText=" + q;
            default:
                return "https://www.google.com/search?q=" + encode(courseSuggestion + " course");
        }
    }

    private static String encode(String s) {
        return URLEncoder.encode(s, StandardCharsets.UTF_8).replace("+", "%20");
    }

    private static boolean notBlank(String s) {
        return s != null && !s.isBlank();
    }

    /** Standard PDF fonts only cover Latin-1; swap common LLM punctuation for safe equivalents. */
    private static String clean(String s) {
        if (s == null) {
            return "";
        }
        return s.replace("\u2192", "->")
                .replace("\u2013", "-")
                .replace("\u2014", "-")
                .replace("\u2022", "-")
                .replace("\u2026", "...")
                .replace("\u00A0", " ");
    }
}
