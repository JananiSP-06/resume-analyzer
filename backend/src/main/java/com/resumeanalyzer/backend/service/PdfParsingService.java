package com.resumeanalyzer.backend.service;

import com.resumeanalyzer.backend.exception.ResumeParsingException;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.cos.COSName;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDResources;
import org.apache.pdfbox.pdmodel.graphics.PDXObject;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;
import org.springframework.stereotype.Service;

import java.io.IOException;

@Service
public class PdfParsingService {

    /**
     * Opens the PDF and extracts everything the structural-analysis step
     * needs: raw text, font usage, per-line X start positions (for column
     * detection), and a count of embedded raster images.
     */
    public ExtractedPdfData extract(byte[] pdfBytes) {
        try (PDDocument document = Loader.loadPDF(pdfBytes)) {

            LayoutAwarePdfStripper stripper = new LayoutAwarePdfStripper();
            stripper.setSortByPosition(true);
            String text = stripper.getText(document);

            int embeddedImageCount = countEmbeddedImages(document);

            return new ExtractedPdfData(
                    text,
                    document.getNumberOfPages(),
                    stripper.getFontNames(),
                    stripper.getLineStartXs(),
                    embeddedImageCount
            );

        } catch (IOException e) {
            throw new ResumeParsingException("Could not read the PDF — is it a valid, unencrypted file?", e);
        }
    }

    private int countEmbeddedImages(PDDocument document) throws IOException {
        int count = 0;
        for (PDPage page : document.getPages()) {
            PDResources resources = page.getResources();
            if (resources == null) continue;

            for (COSName xObjectName : resources.getXObjectNames()) {
                PDXObject xObject = resources.getXObject(xObjectName);
                if (xObject instanceof PDImageXObject) {
                    count++;
                }
            }
        }
        return count;
    }
}
