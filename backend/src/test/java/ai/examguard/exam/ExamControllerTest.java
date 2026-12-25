package ai.examguard.exam;

import ai.examguard.tenant.Tenant;
import ai.examguard.tenant.TenantRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class ExamControllerTest {
    @Autowired MockMvc mvc;
    @Autowired TenantRepository tenants;

    @Test void tenantCanCreateAndListOwnExam() throws Exception {
        String body=mvc.perform(post("/api/v1/tenants").contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Institute A\"}"))
          .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        String id=body.replaceAll(".*\\\"id\\\":\\\"([^\\\"]+).*", "$1");
        mvc.perform(post("/api/v1/exams").header("X-Tenant-Id",id).contentType(MediaType.APPLICATION_JSON).content("{\"title\":\"Mathematics\"}"))
          .andExpect(status().isCreated()).andExpect(jsonPath("$.title").value("Mathematics"));
        mvc.perform(get("/api/v1/exams").header("X-Tenant-Id",id)).andExpect(status().isOk()).andExpect(jsonPath("$[0].title").value("Mathematics"));
    }
    @Test void rejectsInvalidExamWindow() throws Exception {
        Tenant tenant=tenants.save(new Tenant("Institute B"));
        mvc.perform(post("/api/v1/exams").header("X-Tenant-Id",tenant.getId()).contentType(MediaType.APPLICATION_JSON)
          .content("{\"title\":\"Bad window\",\"startsAt\":\"2027-01-01T10:00:00Z\",\"endsAt\":\"2027-01-01T09:00:00Z\"}"))
          .andExpect(status().isBadRequest());
    }
}
