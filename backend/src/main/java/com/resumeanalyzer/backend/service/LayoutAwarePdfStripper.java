package com.resumeanalyzer.backend.service;

import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.pdfbox.text.TextPosition;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Extends PDFBox's text stripper to also collect layout signals we need for
 * the deterministic (non-LLM) structural checks:
 *   - the X-coordinate each line starts at (used to detect multi-column layouts)
 *   - every distinct font name used (used to flag inconsistent formatting)
 */
class LayoutAwarePdfStripper extends PDFTextStripper {

    private final List<Float> lineStartXs = new ArrayList<>();
    private final Set<String> fontNames = new HashSet<>();

    LayoutAwarePdfStripper() throws IOException {
        super();
    }

    @Override
    protected void writeString(String text, List<TextPosition> textPositions) throws IOException {
        if (!textPositions.isEmpty()) {
            lineStartXs.add(textPositions.get(0).getXDirAdj());
            for (TextPosition tp : textPositions) {
                if (tp.getFont() != null && tp.getFont().getName() != null) {
                    fontNames.add(tp.getFont().getName());
                }
            }
        }
        super.writeString(text, textPositions);
    }

    List<Float> getLineStartXs() {
        return lineStartXs;
    }

    Set<String> getFontNames() {
        return fontNames;
    }
}
