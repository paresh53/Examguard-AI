package ai.examguard.assessment;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class AssessmentWorkflowTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;

    private String createTenant(String name) throws Exception {
        MvcResult result = mvc.perform(post("/api/v1/tenants")
                .contentType(MediaType.APPLICATION_JSON)
                .content(mapper.createObjectNode().put("name", name).toString()))
            .andExpect(status().isCreated()).andReturn();
        return mapper.readTree(result.getResponse().getContentAsString()).get("id").asText();
    }

    private String createExam(String tenantId) throws Exception {
        MvcResult result = mvc.perform(post("/api/v1/exams")
                .header("X-Tenant-Id", tenantId)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"title\":\"Workflow test\"}"))
            .andExpect(status().isCreated()).andReturn();
        return mapper.readTree(result.getResponse().getContentAsString()).get("id").asText();
    }

    @Test
    void candidateQuestionSessionAndReviewLifecycleWorks() throws Exception {
        String tenantId = createTenant("Workflow Institute");
        String examId = createExam(tenantId);

        MvcResult candidateResult = mvc.perform(post("/api/v1/candidates")
                .header("X-Tenant-Id", tenantId)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"fullName\":\"Test Candidate\",\"email\":\"candidate@example.test\"}"))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.email").value("candidate@example.test"))
            .andReturn();
        String candidateId = mapper.readTree(candidateResult.getResponse().getContentAsString()).get("id").asText();

        mvc.perform(post("/api/v1/candidates")
                .header("X-Tenant-Id", tenantId)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"fullName\":\"Duplicate Candidate\",\"email\":\"candidate@example.test\"}"))
            .andExpect(status().isConflict());

        mvc.perform(post("/api/v1/exams/" + examId + "/questions")
                .header("X-Tenant-Id", tenantId)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"prompt\":\"2 + 2?\",\"options\":[\"3\",\"4\"],\"correctOption\":1,\"points\":2}"))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.correctOption").value(1));

        mvc.perform(post("/api/v1/exams/" + examId + "/questions")
                .header("X-Tenant-Id", tenantId)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"prompt\":\"Invalid answer index\",\"options\":[\"A\",\"B\"],\"correctOption\":2,\"points\":1}"))
            .andExpect(status().isBadRequest());

        MvcResult sessionResult = mvc.perform(post("/api/v1/exams/" + examId + "/sessions")
                .header("X-Tenant-Id", tenantId)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"candidateId\":\"" + candidateId + "\"}"))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.status").value("INVITED"))
            .andReturn();
        String sessionId = mapper.readTree(sessionResult.getResponse().getContentAsString()).get("id").asText();

        mvc.perform(post("/api/v1/sessions/" + sessionId + "/start").header("X-Tenant-Id", tenantId))
            .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("IN_PROGRESS"));
        mvc.perform(post("/api/v1/sessions/" + sessionId + "/submit").header("X-Tenant-Id", tenantId))
            .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("SUBMITTED"));

        mvc.perform(post("/api/v1/sessions/" + sessionId + "/proctoring-events")
                .header("X-Tenant-Id", tenantId)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"eventType\":\"FACE_NOT_VISIBLE\",\"severity\":\"LOW\",\"details\":\"Test event\"}"))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.reviewStatus").value("PENDING"));

        MvcResult events = mvc.perform(get("/api/v1/proctoring-events").header("X-Tenant-Id", tenantId))
            .andExpect(status().isOk()).andExpect(jsonPath("$[0].eventType").value("FACE_NOT_VISIBLE"))
            .andReturn();
        JsonNode event = mapper.readTree(events.getResponse().getContentAsString()).get(0);

        mvc.perform(patch("/api/v1/proctoring-events/" + event.get("id").asText() + "/review")
                .header("X-Tenant-Id", tenantId)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"reviewStatus\":\"DISMISSED\"}"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.reviewStatus").value("DISMISSED"));
    }

    @Test
    void tenantCannotAccessAnotherTenantsExamOrCandidate() throws Exception {
        String ownerTenant = createTenant("Owner Institute");
        String otherTenant = createTenant("Other Institute");
        String examId = createExam(ownerTenant);

        mvc.perform(get("/api/v1/exams/" + examId + "/questions").header("X-Tenant-Id", otherTenant))
            .andExpect(status().isNotFound());

        mvc.perform(post("/api/v1/exams/" + examId + "/sessions")
                .header("X-Tenant-Id", otherTenant)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"candidateId\":\"00000000-0000-0000-0000-000000000001\"}"))
            .andExpect(status().isNotFound());
    }
}
