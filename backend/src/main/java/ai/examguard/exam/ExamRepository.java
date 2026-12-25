package ai.examguard.exam;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ExamRepository extends JpaRepository<Exam, UUID> {
    List<Exam> findAllByTenant_IdOrderByCreatedAtDesc(UUID tenantId);
    Optional<Exam> findByIdAndTenant_Id(UUID id, UUID tenantId);
}
