package com.resumeanalyzer.backend.service;

import java.util.List;
import java.util.Set;

public class ExtractedPdfData {

    private final String text;
    private final int pageCount;
    private final Set<String> fontNames;
    private final List<Float> lineStartXs;
    private final int embeddedImageCount;

    public ExtractedPdfData(String text, int pageCount, Set<String> fontNames,
                             List<Float> lineStartXs, int embeddedImageCount) {
        this.text = text;
        this.pageCount = pageCount;
        this.fontNames = fontNames;
        this.lineStartXs = lineStartXs;
        this.embeddedImageCount = embeddedImageCount;
    }

    public String getText() {
        return text;
    }

    public int getPageCount() {
        return pageCount;
    }

    public Set<String> getFontNames() {
        return fontNames;
    }

    public List<Float> getLineStartXs() {
        return lineStartXs;
    }

    public int getEmbeddedImageCount() {
        return embeddedImageCount;
    }
}
