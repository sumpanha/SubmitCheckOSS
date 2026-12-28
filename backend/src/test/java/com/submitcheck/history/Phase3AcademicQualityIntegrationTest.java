package com.submitcheck.history;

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

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class Phase3AcademicQualityIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void runsCitationsSimilarityRevisionHistoryDiffAndHonestAiSignals() throws Exception {
        MvcResult regRes = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"fullName":"Researcher Kai","email":"kai@uni.edu","password":"StrongPassword123!"}
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        String token = objectMapper.readTree(regRes.getResponse().getContentAsString()).get("accessToken").asText();

        MvcResult assignRes = mockMvc.perform(post("/api/v1/assignments")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"Academic Quality Essay","courseCode":"RES500"}
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        String assignmentId = objectMapper.readTree(assignRes.getResponse().getContentAsString()).get("id").asText();

        // Upload v1 submission
        String v1Text = """
                # Introduction
                Automated submission checks help university students catch structural gaps early (Taylor, 2024).
                # References
                Taylor, R. (2024). Academic Review Assistants in Higher Education. University Press.
                """;
        MvcResult v1Res = mockMvc.perform(multipart("/api/v1/assignments/" + assignmentId + "/documents")
                        .file(new MockMultipartFile("file", "draft-v1.txt", "text/plain", v1Text.getBytes(StandardCharsets.UTF_8)))
                        .param("role", "SUBMISSION")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isCreated())
                .andReturn();
        String v1Id = objectMapper.readTree(v1Res.getResponse().getContentAsString()).path("document").path("id").asText();

        // Upload v2 submission with added Conclusion + unmatched citation
        String v2Text = """
                # Introduction
                Automated submission checks help university students catch structural gaps early (Taylor, 2024).
                Distributed replication guarantees consistent state across regional clusters (MissingAuthor, 2023).
                # Conclusion
                Careful pre-submission verification improves clarity and citation completeness.
                # References
                Taylor, R. (2024). Academic Review Assistants in Higher Education. University Press.
                """;
        MvcResult v2Res = mockMvc.perform(multipart("/api/v1/assignments/" + assignmentId + "/documents")
                        .file(new MockMultipartFile("file", "draft-v2.txt", "text/plain", v2Text.getBytes(StandardCharsets.UTF_8)))
                        .param("role", "SUBMISSION")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isCreated())
                .andReturn();
        String v2Id = objectMapper.readTree(v2Res.getResponse().getContentAsString()).path("document").path("id").asText();

        // 1. Citation check flags MissingAuthor
        mockMvc.perform(post("/api/v1/assignments/" + assignmentId + "/citations/check")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"targetStyle":"APA_7"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.inTextCount").value(2))
                .andExpect(jsonPath("$.issueCount").value(1))
                .andExpect(jsonPath("$.issues[0].type").value("UNMATCHED_IN_TEXT"));

        // 2. Authorized corpus + Similarity check
        mockMvc.perform(post("/api/v1/assignments/" + assignmentId + "/similarity/corpus")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Course Handout Chapter 2",
                                  "sourceLabel": "Authorized Lecture Notes",
                                  "contentText": "Distributed replication guarantees consistent state across regional clusters during network failures."
                                }
                                """))
                .andExpect(status().isCreated());

        MvcResult simRes = mockMvc.perform(post("/api/v1/assignments/" + assignmentId + "/similarity/check")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.comparedDocumentCount").isNumber())
                .andExpect(jsonPath("$.matches").isArray())
                .andReturn();
        JsonNode simJson = objectMapper.readTree(simRes.getResponse().getContentAsString());
        assertThat(simJson.get("overallSimilarityPercent").asDouble()).isGreaterThan(0.0);
        assertThat(simJson.get("disclaimerText").asText()).contains("Similarity is not automatically plagiarism");

        // 3. Revision history timeline, note, and version diff
        mockMvc.perform(post("/api/v1/assignments/" + assignmentId + "/history/notes")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("""
                                {"documentId":"%s","noteText":"Added Conclusion section after peer review."}
                                """, v2Id)))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/v1/assignments/" + assignmentId + "/history")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.versions.length()").value(2))
                .andExpect(jsonPath("$.versions[0].versionNumber").value(2))
                .andExpect(jsonPath("$.versions[0].notes.length()").value(1));

        mockMvc.perform(get("/api/v1/assignments/" + assignmentId + "/history/compare")
                        .param("fromDocId", v1Id)
                        .param("toDocId", v2Id)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.addedHeadings[0]").value("Conclusion"));

        // 4. Experimental AI-writing signals: DISABLED when opted out, UNAVAILABLE when opted in
        mockMvc.perform(post("/api/v1/assignments/" + assignmentId + "/ai-signals")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DISABLED"));

        mockMvc.perform(patch("/api/v1/users/me")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"aiDetectionEnabled":true}
                                """))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/assignments/" + assignmentId + "/ai-signals")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UNAVAILABLE"))
                .andExpect(jsonPath("$.modelConfigured").value(false));
    }
}
