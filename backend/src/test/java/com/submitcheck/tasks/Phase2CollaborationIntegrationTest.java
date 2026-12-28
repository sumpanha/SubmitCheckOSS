package com.submitcheck.tasks;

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
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class Phase2CollaborationIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void fullPhase2WorkflowTasksAutoAssignPresentationAndSharePlan() throws Exception {
        String tokenA = register("student.a@uni.edu", "Student A");
        String tokenB = register("student.b@uni.edu", "Student B");

        // 1. Create assignment and upload File B (TXT report)
        MvcResult assignRes = mockMvc.perform(post("/api/v1/assignments")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"Cloud Computing Project","courseCode":"CS450"}
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        String assignmentId = objectMapper.readTree(assignRes.getResponse().getContentAsString()).get("id").asText();

        String reportTxt = """
                # 1. Introduction
                This project builds a fault-tolerant job scheduler for university compute labs. We reduce queue wait time during exam weeks.
                # 2. Methodology
                We implemented a containerized worker pool with Redis coordination and idempotent retries across three virtual nodes.
                # 3. Results
                Benchmark runs cut median wait time by 38 percent under peak load with zero dropped jobs.
                """;
        mockMvc.perform(multipart("/api/v1/assignments/" + assignmentId + "/documents")
                        .file(new MockMultipartFile("file", "Cloud_Report.txt", "text/plain",
                                reportTxt.getBytes(StandardCharsets.UTF_8)))
                        .param("role", "SUBMISSION")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isCreated());

        // 2. Create group linked to assignment and add Student B
        MvcResult groupRes = mockMvc.perform(post("/api/v1/groups")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("""
                                {"name":"CS450 Group 4","courseCode":"CS450","assignmentId":"%s"}
                                """, assignmentId)))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode groupJson = objectMapper.readTree(groupRes.getResponse().getContentAsString());
        String groupId = groupJson.get("id").asText();
        String memberAId = groupJson.path("members").get(0).path("id").asText();

        MvcResult memberBRes = mockMvc.perform(post("/api/v1/groups/" + groupId + "/members")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"memberName":"Student B","memberEmail":"student.b@uni.edu","role":"MEMBER","preferredFocus":"Methodology and Testing","availabilityHours":8}
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        String memberBId = objectMapper.readTree(memberBRes.getResponse().getContentAsString()).get("id").asText();

        // 3. Propose fair task distribution
        MvcResult proposedRes = mockMvc.perform(post("/api/v1/groups/" + groupId + "/tasks/propose-distribution")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode tasks = objectMapper.readTree(proposedRes.getResponse().getContentAsString());
        assertThat(tasks.size()).isGreaterThanOrEqualTo(4);
        String firstTaskId = tasks.get(0).get("id").asText();

        // 4. Approve task, move to IN_PROGRESS, and add comment
        mockMvc.perform(post("/api/v1/groups/" + groupId + "/tasks/" + firstTaskId + "/approve")
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.approved").value(true));

        mockMvc.perform(patch("/api/v1/groups/" + groupId + "/tasks/" + firstTaskId)
                        .header("Authorization", "Bearer " + tokenB)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status":"IN_PROGRESS"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"));

        mockMvc.perform(post("/api/v1/groups/" + groupId + "/tasks/" + firstTaskId + "/comments")
                        .header("Authorization", "Bearer " + tokenB)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"body":"Started drafting this section today."}
                                """))
                .andExpect(status().isCreated());

        // 5. My Tasks returns assigned responsibilities for Student B
        mockMvc.perform(get("/api/v1/tasks/my")
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());

        // 6. Export Share Plan (Markdown)
        MvcResult sharePlanRes = mockMvc.perform(get("/api/v1/groups/" + groupId + "/share-plan")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andReturn();
        assertThat(sharePlanRes.getResponse().getContentAsString())
                .contains("# SubmitCheck Group Responsibility Plan")
                .contains("Student A")
                .contains("Student B");

        // 7. Generate document-grounded Presentation Plan (10 minutes)
        MvcResult planRes = mockMvc.perform(post("/api/v1/groups/" + groupId + "/presentations/generate")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"totalDurationMinutes":10}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.sourceDocumentFilename").value("Cloud_Report.txt"))
                .andExpect(jsonPath("$.segments.length()").value(2))
                .andReturn();

        JsonNode planJson = objectMapper.readTree(planRes.getResponse().getContentAsString());
        String planId = planJson.get("id").asText();
        String seg0Id = planJson.path("segments").get(0).path("id").asText();
        assertThat(planJson.path("segments").get(0).path("speakingNotes").asText())
                .contains("fault-tolerant job scheduler");

        // 8. Reassign segment speaker manually & export individual speaker cue sheet
        mockMvc.perform(patch("/api/v1/presentations/" + planId + "/segments/" + seg0Id)
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("""
                                {"memberId":"%s","allocatedSeconds":330}
                                """, memberBId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.segments[0].speakerName").value("Student B"));

        MvcResult exportPres = mockMvc.perform(get("/api/v1/presentations/" + planId + "/export?memberId=" + memberBId)
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isOk())
                .andReturn();
        assertThat(exportPres.getResponse().getContentAsString())
                .contains("Student B")
                .contains("Practice Checklist");

        // 9. Dashboard reflects active group and my tasks
        mockMvc.perform(get("/api/v1/dashboard")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.activeGroupCount").value(1));
        assertThat(memberAId).isNotBlank();
    }

    private String register(String email, String name) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("""
                                {"fullName":"%s","email":"%s","password":"StrongPassword123!"}
                                """, name, email)))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).get("accessToken").asText();
    }
}
