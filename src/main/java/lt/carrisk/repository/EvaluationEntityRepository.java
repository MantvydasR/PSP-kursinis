package lt.carrisk.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface EvaluationEntityRepository extends JpaRepository<EvaluationEntity, Long> {

    List<EvaluationEntity> findByTenantIdOrderByIdAsc(String tenantId);

    Optional<EvaluationEntity> findByIdAndTenantId(Long id, String tenantId);
}
