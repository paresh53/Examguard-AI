package ai.examguard.security;

import ai.examguard.tenant.Tenant;
import ai.examguard.tenant.TenantRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.time.Instant;
import java.util.Locale;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {
    private final AppUserRepository users;
    private final TenantRepository tenants;
    private final PasswordEncoder passwords;
    private final JwtService jwt;
    private final String bootstrapToken;
    public AuthController(AppUserRepository users,TenantRepository tenants,PasswordEncoder passwords,JwtService jwt,
        @Value("${app.bootstrap-token:}") String bootstrapToken) {
        this.users=users; this.tenants=tenants; this.passwords=passwords; this.jwt=jwt; this.bootstrapToken=bootstrapToken;
    }
    public record BootstrapRequest(@NotBlank @Size(max=160) String instituteName,@NotBlank @Size(max=160) String fullName,
        @NotBlank @Email @Size(max=254) String email,@NotBlank @Size(min=12,max=100) String password) {}
    public record LoginRequest(@NotBlank @Email String email,@NotBlank String password) {}
    public record CreateUserRequest(@NotBlank @Size(max=160) String fullName,@NotBlank @Email @Size(max=254) String email,
        @NotBlank @Size(min=12,max=100) String password,@NotBlank String role) {}
    public record AuthResponse(String accessToken,String tokenType,long expiresIn,UUID tenantId,String tenantName,
        String userId,String fullName,String email,String role) {}
    private AuthResponse response(AppUser user) {
        return new AuthResponse(jwt.issue(user),"Bearer",jwt.ttlSeconds(),user.getTenant().getId(),
            user.getTenant().getName(),user.getId().toString(),user.getFullName(),user.getEmail(),user.getRole());
    }
    @PostMapping("/bootstrap")
    @ResponseStatus(HttpStatus.CREATED)
    public AuthResponse bootstrap(@RequestHeader(value="X-Bootstrap-Token",required=false) String supplied,
        @Valid @RequestBody BootstrapRequest input) {
        if(bootstrapToken.isBlank() || supplied==null || !java.security.MessageDigest.isEqual(
            bootstrapToken.getBytes(java.nio.charset.StandardCharsets.UTF_8),supplied.getBytes(java.nio.charset.StandardCharsets.UTF_8)))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,"Invalid bootstrap token");
        if(users.count()!=0) throw new ResponseStatusException(HttpStatus.GONE,"Initial setup has already been completed");
        String email=input.email().trim().toLowerCase(Locale.ROOT);
        Tenant tenant=tenants.save(new Tenant(input.instituteName().trim()));
        AppUser admin=users.save(new AppUser(tenant,input.fullName().trim(),email,passwords.encode(input.password()),"ADMIN"));
        return response(admin);
    }
    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest input) {
        AppUser user=users.findByEmailIgnoreCase(input.email().trim()).orElseThrow(
            ()->new ResponseStatusException(HttpStatus.UNAUTHORIZED,"Invalid email or password"));
        if(!user.isEnabled() || !passwords.matches(input.password(),user.getPasswordHash()))
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,"Invalid email or password");
        return response(user);
    }
    @PostMapping("/users")
    @ResponseStatus(HttpStatus.CREATED)
    public AuthResponse createUser(@RequestHeader("X-Tenant-Id") UUID tenantId,@Valid @RequestBody CreateUserRequest input) {
        if(!"ADMIN".equals(currentRole())) throw new ResponseStatusException(HttpStatus.FORBIDDEN,"Admin role required");
        if(!"STUDENT".equals(input.role())) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Only STUDENT accounts can be created here");
        Tenant tenant=tenants.findById(tenantId).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Workspace not found"));
        String email=input.email().trim().toLowerCase(Locale.ROOT);
        if(users.existsByEmailIgnoreCase(email)) throw new ResponseStatusException(HttpStatus.CONFLICT,"Email is already registered");
        AppUser student=users.save(new AppUser(tenant,input.fullName().trim(),email,passwords.encode(input.password()),"STUDENT"));
        return response(student);
    }
    private String currentRole() {
        var auth=org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
        return auth.getAuthorities().stream().findFirst().map(a->a.getAuthority().replace("ROLE_","")).orElse("");
    }
}