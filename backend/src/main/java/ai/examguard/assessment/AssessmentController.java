package ai.examguard.assessment;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.time.Instant;
import java.util.*;

@RestController
@RequestMapping("/api/v1")
public class AssessmentController {
    private final JdbcTemplate db;
    public AssessmentController(JdbcTemplate db) { this.db = db; }

    public record QuestionInput(@NotBlank @Size(max=10000) String prompt, @NotEmpty List<@NotBlank @Size(max=1000) String> options, @Min(0) int correctOption, @Min(1) @Max(1000) int points) {}
    public record QuestionView(UUID id, UUID examId, String prompt, String optionsJson, int correctOption, int points, Instant createdAt) {}
    public record CandidateInput(@NotBlank @Size(max=160) String fullName, @NotBlank @Email @Size(max=254) String email) {}
    public record CandidateView(UUID id, String fullName, String email, Instant createdAt) {}
    public record SessionInput(@NotNull UUID candidateId) {}
    public record SessionView(UUID id, UUID examId, UUID candidateId, String status, Instant startedAt, Instant submittedAt, Instant createdAt) {}
    public record EventInput(@NotBlank @Size(max=48) String eventType, @NotBlank String severity, @Size(max=4000) String details) {}
    public record EventView(UUID id, UUID sessionId, String eventType, String severity, String details, String reviewStatus, Instant createdAt) {}
    public record ReviewInput(@NotBlank String reviewStatus) {}

    private void requireTenant(UUID tenantId) {
        if (db.queryForObject("select count(*) from tenants where id=?", Integer.class, tenantId) == 0)
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Institute workspace not found");
    }
    private void requireExam(UUID tenantId, UUID examId) {
        if (db.queryForObject("select count(*) from exams where id=? and tenant_id=?", Integer.class, examId, tenantId) == 0)
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Exam not found in this workspace");
    }

    @PostMapping("/exams/{examId}/questions")
    @ResponseStatus(HttpStatus.CREATED)
    public QuestionView addQuestion(@RequestHeader("X-Tenant-Id") UUID tenantId, @PathVariable UUID examId, @Valid @RequestBody QuestionInput input) {
        requireTenant(tenantId); requireExam(tenantId, examId);
        if (input.correctOption() >= input.options().size()) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "correctOption must refer to an existing option");
        UUID id=UUID.randomUUID();
        String options=org.springframework.util.StringUtils.collectionToDelimitedString(input.options(), "\u001f");
        String json=new com.fasterxml.jackson.databind.ObjectMapper().valueToTree(input.options()).toString();
        db.update("insert into questions(id,tenant_id,exam_id,prompt,options,correct_option,points) values (?,?,?,?,?::jsonb,?,?)", id,tenantId,examId,input.prompt().trim(),json,input.correctOption(),input.points());
        return db.queryForObject("select id,exam_id,prompt,options::text,correct_option,points,created_at from questions where id=?", (rs,n)->new QuestionView(rs.getObject(1,UUID.class),rs.getObject(2,UUID.class),rs.getString(3),rs.getString(4),rs.getInt(5),rs.getInt(6),rs.getTimestamp(7).toInstant()), id);
    }
    @GetMapping("/exams/{examId}/questions")
    public List<QuestionView> questions(@RequestHeader("X-Tenant-Id") UUID tenantId, @PathVariable UUID examId) {
        requireTenant(tenantId); requireExam(tenantId,examId);
        return db.query("select id,exam_id,prompt,options::text,correct_option,points,created_at from questions where tenant_id=? and exam_id=? order by created_at", (rs,n)->new QuestionView(rs.getObject(1,UUID.class),rs.getObject(2,UUID.class),rs.getString(3),rs.getString(4),rs.getInt(5),rs.getInt(6),rs.getTimestamp(7).toInstant()),tenantId,examId);
    }
    @PostMapping("/candidates")
    @ResponseStatus(HttpStatus.CREATED)
    public CandidateView addCandidate(@RequestHeader("X-Tenant-Id") UUID tenantId, @Valid @RequestBody CandidateInput input) {
        requireTenant(tenantId); UUID id=UUID.randomUUID();
        try { db.update("insert into candidates(id,tenant_id,full_name,email) values (?,?,?,?)",id,tenantId,input.fullName().trim(),input.email().trim().toLowerCase(Locale.ROOT)); }
        catch (org.springframework.dao.DuplicateKeyException ex) { throw new ResponseStatusException(HttpStatus.CONFLICT,"Candidate email already exists in this workspace"); }
        return db.queryForObject("select id,full_name,email,created_at from candidates where id=?", (rs,n)->new CandidateView(rs.getObject(1,UUID.class),rs.getString(2),rs.getString(3),rs.getTimestamp(4).toInstant()),id);
    }
    @GetMapping("/candidates")
    public List<CandidateView> candidates(@RequestHeader("X-Tenant-Id") UUID tenantId) {
        requireTenant(tenantId);
        return db.query("select id,full_name,email,created_at from candidates where tenant_id=? order by created_at desc",(rs,n)->new CandidateView(rs.getObject(1,UUID.class),rs.getString(2),rs.getString(3),rs.getTimestamp(4).toInstant()),tenantId);
    }
    @PostMapping("/exams/{examId}/sessions")
    @ResponseStatus(HttpStatus.CREATED)
    public SessionView createSession(@RequestHeader("X-Tenant-Id") UUID tenantId,@PathVariable UUID examId,@Valid @RequestBody SessionInput input) {
        requireTenant(tenantId); requireExam(tenantId,examId);
        if(db.queryForObject("select count(*) from candidates where id=? and tenant_id=?",Integer.class,input.candidateId(),tenantId)==0)
            throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Candidate not found in this workspace");
        UUID id=UUID.randomUUID();
        db.update("insert into exam_sessions(id,tenant_id,exam_id,candidate_id) values (?,?,?,?)",id,tenantId,examId,input.candidateId());
        return session(id,tenantId);
    }
    @PostMapping("/sessions/{sessionId}/start")
    public SessionView startSession(@RequestHeader("X-Tenant-Id") UUID tenantId,@PathVariable UUID sessionId) {
        requireTenant(tenantId);
        int updated=db.update("update exam_sessions set status='IN_PROGRESS',started_at=coalesce(started_at,now()) where id=? and tenant_id=? and status='INVITED'",sessionId,tenantId);
        if(updated==0) throw new ResponseStatusException(HttpStatus.CONFLICT,"Session cannot be started; check its status");
        return session(sessionId,tenantId);
    }
    @PostMapping("/sessions/{sessionId}/submit")
    public SessionView submitSession(@RequestHeader("X-Tenant-Id") UUID tenantId,@PathVariable UUID sessionId) {
        requireTenant(tenantId);
        int updated=db.update("update exam_sessions set status='SUBMITTED',submitted_at=now() where id=? and tenant_id=? and status='IN_PROGRESS'",sessionId,tenantId);
        if(updated==0) throw new ResponseStatusException(HttpStatus.CONFLICT,"Only an in-progress session can be submitted");
        return session(sessionId,tenantId);
    }
    private SessionView session(UUID id,UUID tenantId) {
        return db.query("select id,exam_id,candidate_id,status,started_at,submitted_at,created_at from exam_sessions where id=? and tenant_id=?",(rs)->{
            if(!rs.next()) throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Session not found");
            return new SessionView(rs.getObject(1,UUID.class),rs.getObject(2,UUID.class),rs.getObject(3,UUID.class),rs.getString(4),rs.getTimestamp(5)==null?null:rs.getTimestamp(5).toInstant(),rs.getTimestamp(6)==null?null:rs.getTimestamp(6).toInstant(),rs.getTimestamp(7).toInstant());
        },id,tenantId);
    }
    @PostMapping("/sessions/{sessionId}/proctoring-events")
    @ResponseStatus(HttpStatus.CREATED)
    public EventView addEvent(@RequestHeader("X-Tenant-Id") UUID tenantId,@PathVariable UUID sessionId,@Valid @RequestBody EventInput input) {
        requireTenant(tenantId);
        String severity=input.severity().toUpperCase(Locale.ROOT);
        if(!Set.of("INFO","LOW","MEDIUM","HIGH").contains(severity)) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Invalid severity");
        UUID id=UUID.randomUUID();
        int updated=db.update("insert into proctoring_events(id,tenant_id,session_id,event_type,severity,details) select ?,?,?,?, ?,? where exists(select 1 from exam_sessions where id=? and tenant_id=?)",id,tenantId,sessionId,input.eventType(),severity,input.details(),sessionId,tenantId);
        if(updated==0) throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Session not found");
        return event(id,tenantId);
    }
    @GetMapping("/proctoring-events")
    public List<EventView> events(@RequestHeader("X-Tenant-Id") UUID tenantId) {
        requireTenant(tenantId);
        return db.query("select id,session_id,event_type,severity,details,review_status,created_at from proctoring_events where tenant_id=? order by created_at desc",(rs,n)->new EventView(rs.getObject(1,UUID.class),rs.getObject(2,UUID.class),rs.getString(3),rs.getString(4),rs.getString(5),rs.getString(6),rs.getTimestamp(7).toInstant()),tenantId);
    }
    @PatchMapping("/proctoring-events/{eventId}/review")
    public EventView reviewEvent(@RequestHeader("X-Tenant-Id") UUID tenantId,@PathVariable UUID eventId,@Valid @RequestBody ReviewInput input) {
        requireTenant(tenantId); String status=input.reviewStatus().toUpperCase(Locale.ROOT);
        if(!Set.of("CONFIRMED","DISMISSED","PENDING").contains(status)) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Invalid reviewStatus");
        int updated=db.update("update proctoring_events set review_status=? where id=? and tenant_id=?",status,eventId,tenantId);
        if(updated==0) throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Proctoring event not found");
        return event(eventId,tenantId);
    }
    private EventView event(UUID id,UUID tenantId) {
        return db.query("select id,session_id,event_type,severity,details,review_status,created_at from proctoring_events where id=? and tenant_id=?",(rs)->{
            if(!rs.next()) throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Event not found");
            return new EventView(rs.getObject(1,UUID.class),rs.getObject(2,UUID.class),rs.getString(3),rs.getString(4),rs.getString(5),rs.getString(6),rs.getTimestamp(7).toInstant());
        },id,tenantId);
    }
}
