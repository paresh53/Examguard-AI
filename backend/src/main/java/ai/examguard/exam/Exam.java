package ai.examguard.exam;

import ai.examguard.tenant.Tenant;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name="exams", indexes=@Index(name="idx_exams_tenant_created", columnList="tenant_id, created_at"))
public class Exam {
    @Id private UUID id;
    @ManyToOne(fetch=FetchType.LAZY, optional=false) @JoinColumn(name="tenant_id", nullable=false) private Tenant tenant;
    @Column(nullable=false, length=200) private String title;
    @Column(columnDefinition="text") private String description;
    @Column(nullable=false, length=24) private String status;
    @Column(name="starts_at") private Instant startsAt;
    @Column(name="ends_at") private Instant endsAt;
    @Column(name="created_at", nullable=false) private Instant createdAt;
    protected Exam() {}
    public Exam(Tenant tenant, String title, String description, Instant startsAt, Instant endsAt) {
        this.id=UUID.randomUUID(); this.tenant=tenant; this.title=title; this.description=description;
        this.status="DRAFT"; this.startsAt=startsAt; this.endsAt=endsAt; this.createdAt=Instant.now();
    }
    public UUID getId(){return id;} public UUID getTenantId(){return tenant.getId();}
    public String getTitle(){return title;} public String getDescription(){return description;}
    public String getStatus(){return status;} public Instant getStartsAt(){return startsAt;}
    public Instant getEndsAt(){return endsAt;} public Instant getCreatedAt(){return createdAt;}
}
