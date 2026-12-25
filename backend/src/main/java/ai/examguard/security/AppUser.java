package ai.examguard.security;

import ai.examguard.tenant.Tenant;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name="app_users", uniqueConstraints=@UniqueConstraint(name="uk_app_users_email", columnNames="email"))
public class AppUser {
    @Id private UUID id;
    @ManyToOne(fetch=FetchType.LAZY, optional=false)
    @JoinColumn(name="tenant_id", nullable=false) private Tenant tenant;
    @Column(nullable=false, length=160) private String fullName;
    @Column(nullable=false, length=254) private String email;
    @Column(name="password_hash", nullable=false, length=100) private String passwordHash;
    @Column(nullable=false, length=20) private String role;
    @Column(nullable=false) private boolean enabled=true;
    @Column(name="created_at", nullable=false) private Instant createdAt;
    protected AppUser() {}
    public AppUser(Tenant tenant, String fullName, String email, String passwordHash, String role) {
        this.id=UUID.randomUUID(); this.tenant=tenant; this.fullName=fullName; this.email=email;
        this.passwordHash=passwordHash; this.role=role; this.enabled=true; this.createdAt=Instant.now();
    }
    public UUID getId(){return id;} public Tenant getTenant(){return tenant;}
    public String getFullName(){return fullName;} public String getEmail(){return email;}
    public String getPasswordHash(){return passwordHash;} public String getRole(){return role;}
    public boolean isEnabled(){return enabled;} public Instant getCreatedAt(){return createdAt;}
}