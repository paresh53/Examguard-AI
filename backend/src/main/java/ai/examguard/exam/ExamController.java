package ai.examguard.exam;

import ai.examguard.tenant.Tenant;
import ai.examguard.tenant.TenantRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/exams")
public class ExamController {
    private final ExamRepository exams;
    private final TenantRepository tenants;
    public ExamController(ExamRepository exams, TenantRepository tenants) { this.exams=exams; this.tenants=tenants; }

    public record CreateExamRequest(@NotBlank @Size(max=200) String title, @Size(max=10000) String description, Instant startsAt, Instant endsAt) {}
    public record ExamResponse(UUID id, UUID tenantId, String title, String description, String status, Instant startsAt, Instant endsAt, Instant createdAt) {}

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ExamResponse create(@RequestHeader("X-Tenant-Id") UUID tenantId, @Valid @RequestBody CreateExamRequest request) {
        if (request.startsAt()!=null && request.endsAt()!=null && !request.endsAt().isAfter(request.startsAt()))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "endsAt must be after startsAt");
        Tenant tenant=tenants.findById(tenantId).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Tenant not found"));
        return response(exams.save(new Exam(tenant, request.title().trim(), request.description(), request.startsAt(), request.endsAt())));
    }

    @GetMapping
    public List<ExamResponse> list(@RequestHeader("X-Tenant-Id") UUID tenantId) {
        if (!tenants.existsById(tenantId)) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Tenant not found");
        return exams.findAllByTenant_IdOrderByCreatedAtDesc(tenantId).stream().map(this::response).toList();
    }
    @GetMapping("/{id}")
    public ExamResponse get(@RequestHeader("X-Tenant-Id") UUID tenantId, @PathVariable UUID id) {
        return response(exams.findByIdAndTenant_Id(id, tenantId).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Exam not found")));
    }
    private ExamResponse response(Exam e) { return new ExamResponse(e.getId(), e.getTenantId(), e.getTitle(), e.getDescription(), e.getStatus(), e.getStartsAt(), e.getEndsAt(), e.getCreatedAt()); }
}
