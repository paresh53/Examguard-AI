package ai.examguard.tenant;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.time.Instant;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/tenants")
public class TenantController {
    private final TenantRepository tenants;
    public TenantController(TenantRepository tenants) { this.tenants = tenants; }

    public record CreateTenantRequest(@NotBlank @Size(max=160) String name) {}
    public record TenantResponse(UUID id, String name, Instant createdAt) {}

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TenantResponse create(@Valid @RequestBody CreateTenantRequest request) {
        Tenant tenant = tenants.save(new Tenant(request.name().trim()));
        return new TenantResponse(tenant.getId(), tenant.getName(), tenant.getCreatedAt());
    }
}
