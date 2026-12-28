package com.submitcheck.documents;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.List;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AssignmentAndDocumentIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void enforcesOwnershipAndParsesUploadedDocuments() throws Exception {
        String tokenA = registerAndGetToken("owner.a@uni.edu", "Owner A");
        String tokenB = registerAndGetToken("other.b@uni.edu", "Other B");

        MvcResult createRes = mockMvc.perform(post("/api/v1/assignments")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Software Engineering Report",
                                  "courseCode": "SE301",
                                  "description": "Final semester report"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title").value("Software Engineering Report"))
                .andReturn();

        String assignmentId = objectMapper.readTree(createRes.getResponse().getContentAsString()).get("id").asText();

        // Another user cannot access Owner A's assignment
        mockMvc.perform(get("/api/v1/assignments/" + assignmentId)
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isForbidden());

        // Upload valid PDF requirement file
        byte[] pdfBytes = DocumentParserServiceTest.createSamplePdf(List.of(
                "Assignment Brief",
                "Include Introduction and Methodology sections.",
                "Word limit: 1500 to 2500 words."
        ));
        MockMultipartFile pdfPart = new MockMultipartFile(
                "file", "Assignment_Requirements.pdf", "application/pdf", pdfBytes
        );

        MvcResult uploadRes = mockMvc.perform(multipart("/api/v1/assignments/" + assignmentId + "/documents")
                        .file(pdfPart)
                        .param("role", "REQUIREMENT")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.document.fileFormat").value("PDF"))
                .andExpect(jsonPath("$.document.parseStatus").value("PARSED"))
                .andExpect(jsonPath("$.document.wordCount").isNumber())
                .andReturn();

        String docId = objectMapper.readTree(uploadRes.getResponse().getContentAsString())
                .path("document").path("id").asText();

        // Reject spoofed DOCX upload
        MockMultipartFile spoofed = new MockMultipartFile(
                "file", "bad.docx", "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                "definitely not a zip file".getBytes()
        );
        mockMvc.perform(multipart("/api/v1/assignments/" + assignmentId + "/documents")
                        .file(spoofed)
                        .param("role", "SUBMISSION")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_FILE_SIGNATURE"));

        // Fetch parsed detail and delete document
        mockMvc.perform(get("/api/v1/assignments/" + assignmentId + "/documents/" + docId)
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sections").isArray());

        mockMvc.perform(delete("/api/v1/assignments/" + assignmentId + "/documents/" + docId)
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isNoContent());
    }

    private String registerAndGetToken(String email, String name) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("""
                                {"fullName":"%s","email":"%s","password":"StrongPassword123!"}
                                """, name, email)))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode json = objectMapper.readTree(res.getResponse().getContentAsString());
        return json.get("accessToken").asText();
    }
}
