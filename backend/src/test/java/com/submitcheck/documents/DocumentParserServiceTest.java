package com.submitcheck.documents;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.submitcheck.common.exceptions.BadRequestException;
import com.submitcheck.config.SubmitCheckProperties;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.apache.poi.xslf.usermodel.XMLSlideShow;
import org.apache.poi.xslf.usermodel.XSLFSlide;
import org.apache.poi.xslf.usermodel.XSLFTextBox;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import org.apache.poi.xwpf.usermodel.XWPFTable;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DocumentParserServiceTest {

    private final DocumentParserService parser = new DocumentParserService(new ObjectMapper());
    private final FileValidationService validator = new FileValidationService(
            new SubmitCheckProperties(
                    new SubmitCheckProperties.Security("x".repeat(64), 3600, List.of(), false, 30, 180, false, "localhost", 3310),
                    new SubmitCheckProperties.Storage("local", "./data"),
                    new SubmitCheckProperties.Uploads(10_000_000L, 50_000_000L),
                    new SubmitCheckProperties.Ai(false, false)
            )
    );

    @Test
    void parsesPdfDocxPptxTxtAndMp4Accurately() throws Exception {
        byte[] pdfBytes = createSamplePdf(List.of(
                "1. Introduction",
                "This report examines distributed consensus protocols in modern systems (Smith, 2023).",
                "2. Methodology",
                "We benchmarked Raft and Paxos across five simulated nodes.",
                "References",
                "Smith, J. (2023). Consensus in Practice. Academic Press."
        ));
        ParsedDocument pdfParsed = parser.parse(FileFormat.PDF, pdfBytes);
        assertThat(pdfParsed.pageCount()).isEqualTo(1);
        assertThat(pdfParsed.wordCount()).isGreaterThan(20);
        assertThat(pdfParsed.detectedCitationStyle()).isEqualTo("APA_7");
        assertThat(pdfParsed.referenceCount()).isGreaterThanOrEqualTo(1);
        assertThat(pdfParsed.sections()).extracting(ParsedDocument.ParsedSection::heading)
                .anyMatch(h -> h.contains("Introduction"))
                .anyMatch(h -> h.contains("Methodology"));

        byte[] docxBytes = createSampleDocx();
        ParsedDocument docxParsed = parser.parse(FileFormat.DOCX, docxBytes);
        assertThat(docxParsed.tableCount()).isGreaterThanOrEqualTo(1);
        assertThat(docxParsed.sections()).extracting(ParsedDocument.ParsedSection::heading)
                .anyMatch(h -> h.contains("System Architecture"));

        byte[] pptxBytes = createSamplePptx();
        ParsedDocument pptxParsed = parser.parse(FileFormat.PPTX, pptxBytes);
        assertThat(pptxParsed.pageCount()).isEqualTo(2);
        assertThat(pptxParsed.sections()).hasSize(2);

        byte[] txtBytes = """
                # Abstract
                This study evaluates automated requirement verification.
                # Conclusion
                Structured verification reduces missing sections.
                """.getBytes(StandardCharsets.UTF_8);
        ParsedDocument txtParsed = parser.parse(FileFormat.TXT, txtBytes);
        assertThat(txtParsed.sections()).hasSizeGreaterThanOrEqualTo(2);

        byte[] mp4Bytes = createMinimalMp4();
        ParsedDocument mp4Parsed = parser.parse(FileFormat.MP4, mp4Bytes);
        assertThat(mp4Parsed.metadataJson()).contains("isom");
    }

    @Test
    void rejectsSpoofedMagicBytesAndUnsupportedExtensions() {
        var fakePdf = new MockMultipartFile("file", "fake.pdf", "application/pdf", "not a pdf".getBytes());
        assertThatThrownBy(() -> validator.validate(fakePdf))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("valid PDF header");

        var fakeExe = new MockMultipartFile("file", "virus.exe", "application/octet-stream", new byte[]{1, 2, 3, 4});
        assertThatThrownBy(() -> validator.validate(fakeExe))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Unsupported file format");

        var fakeMp4 = new MockMultipartFile("file", "demo.mp4", "video/mp4", "not-an-mp4-container".getBytes());
        assertThatThrownBy(() -> validator.validate(fakeMp4))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("MP4 ftyp");
    }

    static byte[] createSamplePdf(List<String> lines) throws Exception {
        try (PDDocument doc = new PDDocument(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            PDPage page = new PDPage();
            doc.addPage(page);
            try (PDPageContentStream cs = new PDPageContentStream(doc, page)) {
                cs.beginText();
                cs.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), 11);
                cs.setLeading(14.5f);
                cs.newLineAtOffset(50, 740);
                for (String line : lines) {
                    cs.showText(line);
                    cs.newLine();
                }
                cs.endText();
            }
            doc.save(out);
            return out.toByteArray();
        }
    }

    static byte[] createSampleDocx() throws Exception {
        try (XWPFDocument doc = new XWPFDocument(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            XWPFParagraph h1 = doc.createParagraph();
            h1.setStyle("Heading1");
            h1.createRun().setText("1. System Architecture");

            XWPFParagraph p1 = doc.createParagraph();
            p1.createRun().setText("The architecture separates document parsing from requirement matching to ensure reliability and maintainability across academic disciplines.");

            XWPFTable table = doc.createTable(2, 2);
            table.getRow(0).getCell(0).setText("Metric");
            table.getRow(0).getCell(1).setText("Value");
            table.getRow(1).getCell(0).setText("Latency");
            table.getRow(1).getCell(1).setText("120ms");

            doc.write(out);
            return out.toByteArray();
        }
    }

    static byte[] createSamplePptx() throws Exception {
        try (XMLSlideShow ppt = new XMLSlideShow(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            XSLFSlide s1 = ppt.createSlide();
            XSLFTextBox tb1 = s1.createTextBox();
            tb1.setText("Project Overview and Problem Statement");

            XSLFSlide s2 = ppt.createSlide();
            XSLFTextBox tb2 = s2.createTextBox();
            tb2.setText("Evaluation Results and Conclusion");

            ppt.write(out);
            return out.toByteArray();
        }
    }

    static byte[] createMinimalMp4() {
        // Minimal valid ftyp box: 20 bytes total
        ByteBuffer buf = ByteBuffer.allocate(20);
        buf.putInt(20);
        buf.put("ftyp".getBytes(StandardCharsets.US_ASCII));
        buf.put("isom".getBytes(StandardCharsets.US_ASCII));
        buf.putInt(512);
        buf.put("isom".getBytes(StandardCharsets.US_ASCII));
        return buf.array();
    }
}
