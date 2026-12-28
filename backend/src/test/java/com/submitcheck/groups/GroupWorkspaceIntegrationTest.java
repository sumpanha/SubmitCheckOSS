package com.submitcheck.groups;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class GroupWorkspaceIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void createsGroupInvitesTeammateAndEnforcesGroupAccess() throws Exception {
        String leaderToken = register("leader@uni.edu", "Student A");
        String teammateToken = register("teammate@uni.edu", "Student B");
        String outsiderToken = register("outsider@uni.edu", "Outsider C");

        MvcResult createRes = mockMvc.perform(post("/api/v1/groups")
                        .header("Authorization", "Bearer " + leaderToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Software Engineering Final Assignment",
                                  "courseCode": "SE401",
                                  "description": "Group project workspace"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.members.length()").value(1))
                .andExpect(jsonPath("$.members[0].role").value("OWNER"))
                .andReturn();

        String groupId = objectMapper.readTree(createRes.getResponse().getContentAsString()).get("id").asText();

        // Add Student B
        mockMvc.perform(post("/api/v1/groups/" + groupId + "/members")
                        .header("Authorization", "Bearer " + leaderToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "memberName": "Student B",
                                  "memberEmail": "teammate@uni.edu",
                                  "role": "MEMBER",
                                  "preferredFocus": "Methodology and System Design",
                                  "availabilityHours": 8
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.memberName").value("Student B"));

        // Student B can access the group
        mockMvc.perform(get("/api/v1/groups/" + groupId)
                        .header("Authorization", "Bearer " + teammateToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.members.length()").value(2));

        // Outsider C is blocked with 403
        mockMvc.perform(get("/api/v1/groups/" + groupId)
                        .header("Authorization", "Bearer " + outsiderToken))
                .andExpect(status().isForbidden());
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
