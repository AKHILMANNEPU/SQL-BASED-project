package com.akhil.prep;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ApiFlowIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private PasswordEncoder passwordEncoder;

    @Test
    void fullEndToEndFlowAndSecurityRules() throws Exception {
        // 1. Seeded admin login works
        MvcResult adminLoginRes = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"admin@prep.com","password":"admin123"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("ADMIN"))
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andReturn();
        String adminToken = objectMapper.readTree(adminLoginRes.getResponse().getContentAsString())
                .get("token").asText();

        // 2. Register Student A and Student B
        MvcResult regA = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Student A","email":"studenta@test.com","password":"password123"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("STUDENT"))
                .andReturn();
        String tokenA = objectMapper.readTree(regA.getResponse().getContentAsString()).get("token").asText();

        MvcResult regB = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Student B","email":"studentb@test.com","password":"password123"}
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        String tokenB = objectMapper.readTree(regB.getResponse().getContentAsString()).get("token").asText();

        // 3. Student gets 403 on /api/admin/**
        mockMvc.perform(get("/api/admin/topics")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isForbidden());

        // 4. Admin CSV import rejects invalid row with row number
        String badCsv = """
                topic,category,difficulty,question,option_a,option_b,option_c,option_d,correct,explanation
                Time and Work,APTITUDE,EASY,"Valid Q?",1,2,3,4,B,"Ok"
                Time and Work,APTITUDE,EASY,"Bad Q?",1,2,3,4,,"Missing"
                """;
        mockMvc.perform(multipart("/api/admin/questions/import")
                        .file(new MockMultipartFile("file", "bad.csv", "text/csv", badCsv.getBytes(StandardCharsets.UTF_8)))
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("Row 3")));

        // 5. Admin imports valid CSV (2 questions)
        String goodCsv = """
                topic,category,difficulty,question,option_a,option_b,option_c,option_d,correct,explanation
                Time and Work,APTITUDE,EASY,"A does a job in 10 days, B in 15. Together?",5,6,8,12,B,"6 days"
                Java & OOP Concepts,TECHNICAL,MEDIUM,"Which keyword prevents inheritance?",static,abstract,final,private,C,"final keyword"
                """;
        mockMvc.perform(multipart("/api/admin/questions/import")
                        .file(new MockMultipartFile("file", "good.csv", "text/csv", goodCsv.getBytes(StandardCharsets.UTF_8)))
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.importedCount").value(2));

        // 6. Admin creates draft test, adds all 2 questions, publishes
        MvcResult testRes = mockMvc.perform(post("/api/admin/tests")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"Integration Mock","description":"Test","durationMin":15,"marksPerQ":1.00,"negativeMarks":0.25}
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        long testId = objectMapper.readTree(testRes.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(post("/api/admin/tests/" + testId + "/questions")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"randomCount": 2}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.questionCount").value(2));

        mockMvc.perform(patch("/api/admin/tests/" + testId + "/status")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status":"PUBLISHED"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PUBLISHED"));

        // 7. Student A starts attempt and verifies NO isCorrect/correct field in start response
        MvcResult startRes = mockMvc.perform(post("/api/tests/" + testId + "/attempts")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isCreated())
                .andReturn();

        String startJson = startRes.getResponse().getContentAsString();
        assertFalse(startJson.contains("isCorrect"), "Start attempt payload must not leak isCorrect");
        JsonNode startNode = objectMapper.readTree(startJson);
        long attemptId = startNode.get("attemptId").asLong();
        JsonNode q1 = startNode.get("questions").get(0);
        assertNull(q1.get("options").get(0).get("correct"), "Options must not leak correct flag");

        long q1Id = q1.get("id").asLong();
        long optId = q1.get("options").get(0).get("id").asLong();

        // 8. Student A saves an answer and submits
        mockMvc.perform(put("/api/attempts/" + attemptId + "/answers")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"questionId\":" + q1Id + ",\"optionId\":" + optId + ",\"timeSpent\":12}"))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/attempts/" + attemptId + "/submit")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.attemptId").value(attemptId));

        // 9. Second submit of the same attempt returns 400
        mockMvc.perform(post("/api/attempts/" + attemptId + "/submit")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Attempt already submitted"));

        // 10. Student A can open own result; Student B gets 403
        mockMvc.perform(get("/api/attempts/" + attemptId + "/result")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.questions").isArray());

        mockMvc.perform(get("/api/attempts/" + attemptId + "/result")
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isForbidden());

        // 11. Analytics and Leaderboard return 200
        mockMvc.perform(get("/api/analytics/me/topics")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalAttempts").value(1));

        mockMvc.perform(get("/api/leaderboard/tests/" + testId)
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].studentName").value("Student A"));
    }
}
