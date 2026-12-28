package com.submitcheck.analysis;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.io.ByteArrayOutputStream;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class Phase1EndToEndIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void fullWorkflowFromUploadToExtractionReviewComparisonAndReportDownload() throws Exception {
        // 1. Register student
        MvcResult regRes = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"fullName":"Maya Lin","email":"maya.lin@uni.edu","password":"StrongPassword123!","institution":"Tech Univ"}
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        String token = objectMapper.readTree(regRes.getResponse().getContentAsString()).get("accessToken").asText();

        // 2. Create assignment
        MvcResult assignRes = mockMvc.perform(post("/api/v1/assignments")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"Distributed Systems Final Report","courseCode":"CS410","description":"End-to-end report"}
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        String assignmentId = objectMapper.readTree(assignRes.getResponse().getContentAsString()).get("id").asText();

        // 3. Upload File A: Assignment_Requirements.pdf
        byte[] reqPdf = buildPdf(List.of(
                "CS410 Distributed Systems Assignment Brief",
                "Required sections: Introduction, Methodology, Conclusion, and References.",
                "Word limit: between 100 and 1000 words.",
                "Use APA 7 citation style with at least 2 academic references.",
                "Include at least 1 architecture diagram.",
                "Rubric: System fault tolerance analysis (30%)"
        ));
        mockMvc.perform(multipart("/api/v1/assignments/" + assignmentId + "/documents")
                        .file(new MockMultipartFile("file", "Assignment_Requirements.pdf", "application/pdf", reqPdf))
                        .param("role", "REQUIREMENT")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.document.parseStatus").value("PARSED"));

        // 4. Extract requirements
        MvcResult extractRes = mockMvc.perform(post("/api/v1/assignments/" + assignmentId + "/requirements/extract")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode extractedArray = objectMapper.readTree(extractRes.getResponse().getContentAsString());
        assertThat(extractedArray.size()).isGreaterThanOrEqualTo(6);

        // 5. Confirm requirements after student review
        mockMvc.perform(post("/api/v1/assignments/" + assignmentId + "/requirements/confirm")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].userVerified").value(true));

        // 6. Upload File B: My_Final_Report.docx (has Introduction & Methodology & References, missing Conclusion)
        byte[] subDocx = buildStudentDocx();
        mockMvc.perform(multipart("/api/v1/assignments/" + assignmentId + "/documents")
                        .file(new MockMultipartFile("file", "My_Final_Report.docx",
                                "application/vnd.openxmlformats-officedocument.wordprocessingml.document", subDocx))
                        .param("role", "SUBMISSION")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.document.fileFormat").value("DOCX"))
                .andExpect(jsonPath("$.document.parseStatus").value("PARSED"));

        // 7. Run analysis
        MvcResult analysisRes = mockMvc.perform(post("/api/v1/assignments/" + assignmentId + "/analyses")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.run.status").value("COMPLETED"))
                .andExpect(jsonPath("$.run.metCount").isNumber())
                .andExpect(jsonPath("$.findings").isArray())
                .andExpect(jsonPath("$.submissionSections").isArray())
                .andReturn();

        JsonNode analysisJson = objectMapper.readTree(analysisRes.getResponse().getContentAsString());
        String analysisId = analysisJson.path("run").path("id").asText();
        assertThat(analysisJson.path("run").path("metCount").asInt()).isGreaterThanOrEqualTo(3);
        assertThat(analysisJson.path("run").path("notMetCount").asInt()).isGreaterThanOrEqualTo(1); // Missing Conclusion

        // 8. Download Markdown report & JSON report
        MvcResult mdRes = mockMvc.perform(get("/api/v1/analyses/" + analysisId + "/report?format=markdown")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition", org.hamcrest.Matchers.containsString(".md")))
                .andReturn();
        String mdContent = mdRes.getResponse().getContentAsString();
        assertThat(mdContent).contains("# SubmitCheck Analysis Report");
        assertThat(mdContent).contains("Disclaimer:");
        assertThat(mdContent).contains("Required Section: Conclusion");

        mockMvc.perform(get("/api/v1/analyses/" + analysisId + "/report?format=json")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON));

        // 9. Dashboard reflects the analyzed assignment and report
        mockMvc.perform(get("/api/v1/dashboard")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalAssignments").value(1))
                .andExpect(jsonPath("$.analyzedAssignments").value(1))
                .andExpect(jsonPath("$.totalReports").value(1));
    }

    private byte[] buildPdf(List<String> lines) throws Exception {
        try (PDDocument doc = new PDDocument(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            PDPage page = new PDPage();
            doc.addPage(page);
            try (PDPageContentStream cs = new PDPageContentStream(doc, page)) {
                cs.beginText();
                cs.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), 11);
                cs.setLeading(15f);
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

    private byte[] buildStudentDocx() throws Exception {
        try (XWPFDocument doc = new XWPFDocument(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            addPara(doc, "Heading1", "1. Introduction");
            addPara(doc, null, "Distributed systems require strong fault tolerance mechanisms to survive network partitions and node failures in production clusters (Lamport, 2021). "
                    + "In this report we examine quorum replication, leader election stability, and crash-recovery guarantees across multi-region deployments. "
                    + "Our analysis compares deterministic failure models with practical latency tradeoffs observed in real-world storage engines (Ongaro, 2022).");

            addPara(doc, "Heading1", "2. Methodology");
            addPara(doc, null, "We implemented a five-node replicated state machine harness and injected controlled packet drops, clock skew, and leader crashes during sustained write workloads. "
                    + "Each experiment ran across ten trials while recording commit latency, throughput degradation, and recovery time after partition healing. "
                    + "Figure 1: System architecture diagram illustrating consensus log replication across five availability zones.");

            addPara(doc, "Heading1", "References");
            addPara(doc, null, "Lamport, L. (2021). Consensus and Fault Tolerance in Replicated Systems. ACM Computing Surveys.");
            addPara(doc, null, "Ongaro, D. (2022). In Search of an Understandable Consensus Algorithm. USENIX Press.");

            doc.write(out);
            return out.toByteArray();
        }
    }

    private void addPara(XWPFDocument doc, String style, String text) {
        XWPFParagraph p = doc.createParagraph();
        if (style != null) p.setStyle(style);
        p.createRun().setText(text);
    }
}
