package com.submitcheck.documents;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.poi.xslf.usermodel.*;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import org.springframework.stereotype.Service;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class DocumentParserService {

    private static final Pattern NUMBERED_HEADING = Pattern.compile("^(\\d+(?:\\.\\d+){0,2})\\s+([A-Z][\\w\\s,&:/()\\-]{2,85})$");
    private static final Pattern MARKDOWN_HEADING = Pattern.compile("^(#{1,4})\\s+(.{2,120})$");
    private static final Pattern FIGURE_CAPTION = Pattern.compile("(?im)^\\s*(?:fig(?:ure)?\\.?\\s*\\d+|diagram\\s*\\d+)[:.\\-\\s]");
    private static final Pattern TABLE_CAPTION = Pattern.compile("(?im)^\\s*table\\s*\\d+[:.\\-\\s]");
    private static final Pattern IEEE_CITATION = Pattern.compile("\\[\\d+(?:\\s*[,\\-–]\\s*\\d+)*]");
    private static final Pattern APA_CITATION = Pattern.compile("\\([A-Z][A-Za-z\\-]+(?:\\s+(?:&|and)\\s+[A-Z][A-Za-z\\-]+|\\s+et\\s+al\\.)?,\\s*(?:19|20)\\d{2}[a-z]?(?:,\\s*p{1,2}\\.\\s*\\d+)?\\)");
    private static final Pattern HARVARD_CITATION = Pattern.compile("\\([A-Z][A-Za-z\\-]+(?:\\s+and\\s+[A-Z][A-Za-z\\-]+|\\s+et\\s+al\\.)?\\s+(?:19|20)\\d{2}(?::\\s*\\d+)?\\)");
    private static final Pattern MLA_CITATION = Pattern.compile("\\([A-Z][A-Za-z\\-]+\\s+\\d{1,4}\\)");

    private static final Set<String> COMMON_ACADEMIC_HEADINGS = Set.of(
            "abstract", "executive summary", "introduction", "background", "problem statement",
            "objectives", "literature review", "related work", "methodology", "methods",
            "system design", "architecture", "implementation", "experiments", "testing",
            "evaluation", "results", "findings", "analysis", "discussion", "limitations",
            "future work", "conclusion", "conclusions", "recommendations", "references",
            "bibliography", "works cited", "appendix", "appendices"
    );

    private final ObjectMapper objectMapper;

    public DocumentParserService(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public ParsedDocument parse(FileFormat format, byte[] bytes) throws IOException {
        return switch (format) {
            case PDF -> parsePdf(bytes);
            case DOCX -> parseDocx(bytes);
            case PPTX -> parsePptx(bytes);
            case TXT -> parseTxt(bytes);
            case MP4 -> parseMp4(bytes);
        };
    }

    private ParsedDocument parsePdf(byte[] bytes) throws IOException {
        try (PDDocument pdf = Loader.loadPDF(bytes)) {
            int pages = pdf.getNumberOfPages();
            PDFTextStripper stripper = new PDFTextStripper();
            List<PageLine> pageLines = new ArrayList<>();
            StringBuilder fullText = new StringBuilder();

            for (int page = 1; page <= pages; page++) {
                stripper.setStartPage(page);
                stripper.setEndPage(page);
                String pageText = stripper.getText(pdf);
                if (pageText != null && !pageText.isBlank()) {
                    fullText.append(pageText).append("\n");
                    for (String rawLine : pageText.split("\\r?\\n")) {
                        String trimmed = rawLine.trim();
                        if (!trimmed.isEmpty()) {
                            pageLines.add(new PageLine(page, trimmed, null));
                        }
                    }
                }
            }

            String text = fullText.toString().trim();
            int totalWords = countWords(text);
            boolean scannedLikely = pages > 0 && totalWords < Math.max(10, pages * 5);

            List<ParsedDocument.ParsedSection> sections = buildSectionsFromLines(pageLines);
            int figures = countMatches(FIGURE_CAPTION, text);
            int tables = countMatches(TABLE_CAPTION, text);
            int refs = countReferences(sections, text);
            String citationStyle = detectCitationStyle(text);

            Map<String, Object> meta = new LinkedHashMap<>();
            meta.put("format", "PDF");
            meta.put("pageCount", pages);
            meta.put("scannedOrLowTextDensity", scannedLikely);

            return new ParsedDocument(text, totalWords, pages, figures, tables, refs, citationStyle, toJson(meta), sections);
        }
    }

    private ParsedDocument parseDocx(byte[] bytes) throws IOException {
        try (XWPFDocument doc = new XWPFDocument(new ByteArrayInputStream(bytes))) {
            List<PageLine> lines = new ArrayList<>();
            StringBuilder fullText = new StringBuilder();
            int estimatedPage = 1;
            int wordsSincePageBreak = 0;

            for (XWPFParagraph paragraph : doc.getParagraphs()) {
                String text = paragraph.getText();
                if (text == null || text.isBlank()) {
                    continue;
                }
                String trimmed = text.trim();
                fullText.append(trimmed).append("\n");
                Integer explicitHeadingLevel = detectDocxHeadingLevel(paragraph.getStyle());
                lines.add(new PageLine(estimatedPage, trimmed, explicitHeadingLevel));
                wordsSincePageBreak += countWords(trimmed);
                if (wordsSincePageBreak >= 380) {
                    estimatedPage++;
                    wordsSincePageBreak = 0;
                }
            }

            // Include text inside tables for completeness, while counting actual DOCX tables
            int nativeTables = doc.getTables().size();
            int nativePictures = doc.getAllPictures().size();

            String text = fullText.toString().trim();
            int totalWords = countWords(text);
            List<ParsedDocument.ParsedSection> sections = buildSectionsFromLines(lines);

            int captionFigures = countMatches(FIGURE_CAPTION, text);
            int captionTables = countMatches(TABLE_CAPTION, text);
            int figures = Math.max(nativePictures, captionFigures);
            int tables = Math.max(nativeTables, captionTables);
            int refs = countReferences(sections, text);
            String citationStyle = detectCitationStyle(text);

            Map<String, Object> meta = new LinkedHashMap<>();
            meta.put("format", "DOCX");
            meta.put("estimatedPageCount", estimatedPage);
            meta.put("embeddedPictures", nativePictures);
            meta.put("nativeTables", nativeTables);

            return new ParsedDocument(text, totalWords, estimatedPage, figures, tables, refs, citationStyle, toJson(meta), sections);
        }
    }

    private ParsedDocument parsePptx(byte[] bytes) throws IOException {
        try (XMLSlideShow ppt = new XMLSlideShow(new ByteArrayInputStream(bytes))) {
            List<XSLFSlide> slides = ppt.getSlides();
            List<ParsedDocument.ParsedSection> sections = new ArrayList<>();
            StringBuilder fullText = new StringBuilder();
            int tables = 0;
            int figures = 0;
            int paragraphCursor = 0;

            for (int i = 0; i < slides.size(); i++) {
                XSLFSlide slide = slides.get(i);
                int slideNumber = i + 1;
                String title = slide.getTitle();
                String heading = (title != null && !title.isBlank())
                        ? "Slide " + slideNumber + ": " + title.trim()
                        : "Slide " + slideNumber;

                StringBuilder slideText = new StringBuilder();
                int startPara = paragraphCursor;
                for (XSLFShape shape : slide.getShapes()) {
                    if (shape instanceof XSLFTextShape textShape) {
                        String st = textShape.getText();
                        if (st != null && !st.isBlank()) {
                            slideText.append(st.trim()).append("\n");
                            paragraphCursor++;
                        }
                    } else if (shape instanceof XSLFTable) {
                        tables++;
                    } else if (shape instanceof XSLFPictureShape) {
                        figures++;
                    }
                }
                String body = slideText.toString().trim();
                fullText.append(heading).append("\n").append(body).append("\n\n");
                sections.add(new ParsedDocument.ParsedSection(
                        i,
                        truncate(heading, 290),
                        1,
                        slideNumber,
                        startPara,
                        Math.max(startPara, paragraphCursor - 1),
                        countWords(body),
                        body
                ));
            }

            String text = fullText.toString().trim();
            int totalWords = countWords(text);
            int refs = countReferences(sections, text);
            String citationStyle = detectCitationStyle(text);

            Map<String, Object> meta = new LinkedHashMap<>();
            meta.put("format", "PPTX");
            meta.put("slideCount", slides.size());
            meta.put("pictureShapes", figures);
            meta.put("tableShapes", tables);

            return new ParsedDocument(text, totalWords, slides.size(), figures, tables, refs, citationStyle, toJson(meta), sections);
        }
    }

    private ParsedDocument parseTxt(byte[] bytes) {
        String raw = new String(bytes, StandardCharsets.UTF_8);
        List<PageLine> lines = new ArrayList<>();
        int estimatedPage = 1;
        int wordsOnPage = 0;

        for (String line : raw.split("\\r?\\n")) {
            String trimmed = line.trim();
            if (trimmed.isEmpty()) continue;
            lines.add(new PageLine(estimatedPage, trimmed, null));
            wordsOnPage += countWords(trimmed);
            if (wordsOnPage >= 400) {
                estimatedPage++;
                wordsOnPage = 0;
            }
        }

        String text = raw.trim();
        int totalWords = countWords(text);
        List<ParsedDocument.ParsedSection> sections = buildSectionsFromLines(lines);
        int figures = countMatches(FIGURE_CAPTION, text);
        int tables = countMatches(TABLE_CAPTION, text);
        int refs = countReferences(sections, text);
        String citationStyle = detectCitationStyle(text);

        Map<String, Object> meta = new LinkedHashMap<>();
        meta.put("format", "TXT");
        meta.put("lineCount", lines.size());

        return new ParsedDocument(text, totalWords, estimatedPage, figures, tables, refs, citationStyle, toJson(meta), sections);
    }

    private ParsedDocument parseMp4(byte[] bytes) {
        String majorBrand = bytes.length >= 12
                ? new String(bytes, 8, 4, StandardCharsets.US_ASCII).replaceAll("[^\\x20-\\x7E]", "")
                : "unknown";
        Double durationSeconds = extractMp4DurationSeconds(bytes);

        Map<String, Object> meta = new LinkedHashMap<>();
        meta.put("format", "MP4");
        meta.put("majorBrand", majorBrand);
        meta.put("fileSizeBytes", bytes.length);
        meta.put("durationSeconds", durationSeconds);
        meta.put("transcriptExtracted", false);

        String summary = "MP4 media file validated (brand: " + majorBrand
                + (durationSeconds != null ? String.format(Locale.ROOT, ", duration: %.1f seconds", durationSeconds) : "")
                + "). Speech/visual rubric verification requires manual review or transcript upload.";

        List<ParsedDocument.ParsedSection> sections = List.of(
                new ParsedDocument.ParsedSection(0, "Video Media Summary", 1, 1, 0, 0, countWords(summary), summary)
        );

        return new ParsedDocument(summary, 0, 1, 0, 0, 0, "UNKNOWN", toJson(meta), sections);
    }

    private Double extractMp4DurationSeconds(byte[] bytes) {
        int limit = bytes.length - 8;
        int offset = 0;
        while (offset <= limit) {
            long boxSize = Integer.toUnsignedLong(ByteBuffer.wrap(bytes, offset, 4).getInt());
            if (boxSize < 8 || offset + boxSize > bytes.length) break;
            String type = new String(bytes, offset + 4, 4, StandardCharsets.US_ASCII);
            if ("moov".equals(type)) {
                return findMvhdDuration(bytes, offset + 8, (int) (offset + boxSize));
            }
            offset += (int) boxSize;
        }
        return null;
    }

    private Double findMvhdDuration(byte[] bytes, int start, int end) {
        int offset = start;
        while (offset <= end - 8) {
            long boxSize = Integer.toUnsignedLong(ByteBuffer.wrap(bytes, offset, 4).getInt());
            if (boxSize < 8 || offset + boxSize > end) break;
            String type = new String(bytes, offset + 4, 4, StandardCharsets.US_ASCII);
            if ("mvhd".equals(type) && offset + 28 <= end) {
                int version = bytes[offset + 8] & 0xFF;
                if (version == 0 && offset + 28 <= end) {
                    long timescale = Integer.toUnsignedLong(ByteBuffer.wrap(bytes, offset + 20, 4).getInt());
                    long duration = Integer.toUnsignedLong(ByteBuffer.wrap(bytes, offset + 24, 4).getInt());
                    if (timescale > 0) return (double) duration / timescale;
                } else if (version == 1 && offset + 40 <= end) {
                    long timescale = Integer.toUnsignedLong(ByteBuffer.wrap(bytes, offset + 28, 4).getInt());
                    long duration = ByteBuffer.wrap(bytes, offset + 32, 8).getLong();
                    if (timescale > 0) return (double) duration / timescale;
                }
            }
            offset += (int) boxSize;
        }
        return null;
    }

    private List<ParsedDocument.ParsedSection> buildSectionsFromLines(List<PageLine> lines) {
        if (lines.isEmpty()) {
            return List.of();
        }
        List<ParsedDocument.ParsedSection> sections = new ArrayList<>();
        String currentHeading = "Document Overview";
        int currentLevel = 1;
        Integer currentPage = lines.get(0).page();
        int currentParaStart = 0;
        StringBuilder currentBody = new StringBuilder();
        int paraIndex = 0;

        for (PageLine pl : lines) {
            HeadingMatch headingMatch = detectHeading(pl.text(), pl.explicitHeadingLevel());
            if (headingMatch != null) {
                if (currentBody.length() > 0 || !sections.isEmpty() || !"Document Overview".equals(currentHeading)) {
                    String body = currentBody.toString().trim();
                    if (!body.isEmpty() || !"Document Overview".equals(currentHeading)) {
                        sections.add(new ParsedDocument.ParsedSection(
                                sections.size(),
                                truncate(currentHeading, 290),
                                currentLevel,
                                currentPage,
                                currentParaStart,
                                Math.max(currentParaStart, paraIndex - 1),
                                countWords(body),
                                body
                        ));
                    }
                }
                currentHeading = headingMatch.title();
                currentLevel = headingMatch.level();
                currentPage = pl.page();
                currentParaStart = paraIndex;
                currentBody = new StringBuilder();
            } else {
                if (currentBody.length() > 0) currentBody.append("\n");
                currentBody.append(pl.text());
                paraIndex++;
            }
        }

        String tail = currentBody.toString().trim();
        if (!tail.isEmpty() || !"Document Overview".equals(currentHeading) || sections.isEmpty()) {
            sections.add(new ParsedDocument.ParsedSection(
                    sections.size(),
                    truncate(currentHeading, 290),
                    currentLevel,
                    currentPage,
                    currentParaStart,
                    Math.max(currentParaStart, paraIndex - 1),
                    countWords(tail),
                    tail
            ));
        }

        return sections;
    }

    private Integer detectDocxHeadingLevel(String style) {
        if (style == null) return null;
        String lower = style.toLowerCase(Locale.ROOT);
        if (lower.startsWith("heading")) {
            String digits = lower.replaceAll("\\D+", "");
            if (!digits.isEmpty()) {
                int lvl = Integer.parseInt(digits);
                return Math.max(1, Math.min(6, lvl));
            }
            return 1;
        }
        if (lower.equals("title") || lower.equals("subtitle")) {
            return 1;
        }
        return null;
    }

    private HeadingMatch detectHeading(String line, Integer explicitLevel) {
        if (explicitLevel != null) {
            return new HeadingMatch(line.replaceAll("^#+\\s*", "").trim(), explicitLevel);
        }
        Matcher md = MARKDOWN_HEADING.matcher(line);
        if (md.matches()) {
            return new HeadingMatch(md.group(2).trim(), md.group(1).length());
        }
        if (line.length() > 95 || line.endsWith(".")) {
            return null;
        }
        String normalized = line.replaceAll("^\\d+(?:\\.\\d+)*[.):]?\\s*", "")
                .replaceAll(":$", "")
                .trim()
                .toLowerCase(Locale.ROOT);
        if (COMMON_ACADEMIC_HEADINGS.contains(normalized)) {
            int lvl = line.matches("^\\d+\\.\\d+.*") ? 2 : 1;
            return new HeadingMatch(line.replaceAll(":$", "").trim(), lvl);
        }
        Matcher num = NUMBERED_HEADING.matcher(line);
        if (num.matches() && countWords(line) <= 10) {
            int dots = num.group(1).split("\\.").length;
            return new HeadingMatch(line.trim(), Math.min(3, dots));
        }
        return null;
    }

    private int countReferences(List<ParsedDocument.ParsedSection> sections, String fullText) {
        for (ParsedDocument.ParsedSection s : sections) {
            String lowerHeading = s.heading().toLowerCase(Locale.ROOT);
            if (lowerHeading.contains("reference") || lowerHeading.contains("bibliography") || lowerHeading.contains("works cited")) {
                long lines = Arrays.stream(s.contentText().split("\\r?\\n"))
                        .map(String::trim)
                        .filter(l -> l.length() >= 20)
                        .count();
                if (lines > 0) return (int) lines;
            }
        }
        // Fallback: check numbered bibliography entries at the bottom of the text
        Matcher ieeeRefs = Pattern.compile("(?m)^\\[\\d+]\\s+.{15,}").matcher(fullText);
        int count = 0;
        while (ieeeRefs.find()) count++;
        return count;
    }

    private String detectCitationStyle(String text) {
        int ieee = countMatches(IEEE_CITATION, text);
        int apa = countMatches(APA_CITATION, text);
        int harvard = countMatches(HARVARD_CITATION, text);
        int mla = countMatches(MLA_CITATION, text);

        int max = Math.max(Math.max(ieee, apa), Math.max(harvard, mla));
        if (max == 0) return "UNKNOWN";
        if (ieee == max) return "IEEE";
        if (apa == max) return "APA_7";
        if (harvard == max) return "HARVARD";
        return "MLA_9";
    }

    public static int countWords(String text) {
        if (text == null || text.isBlank()) return 0;
        String trimmed = text.trim();
        return trimmed.split("\\s+").length;
    }

    private int countMatches(Pattern pattern, String text) {
        if (text == null || text.isEmpty()) return 0;
        Matcher m = pattern.matcher(text);
        int c = 0;
        while (m.find()) c++;
        return c;
    }

    private String truncate(String s, int maxLen) {
        return s.length() <= maxLen ? s : s.substring(0, maxLen);
    }

    private String toJson(Map<String, Object> map) {
        try {
            return objectMapper.writeValueAsString(map);
        } catch (JsonProcessingException ex) {
            return "{}";
        }
    }

    private record PageLine(int page, String text, Integer explicitHeadingLevel) {}
    private record HeadingMatch(String title, int level) {}
}
