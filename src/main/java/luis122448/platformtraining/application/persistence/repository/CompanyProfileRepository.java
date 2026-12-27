package luis122448.platformtraining.application.persistence.repository;

import luis122448.platformtraining.application.persistence.entity.CompanyProfileEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CompanyProfileRepository extends JpaRepository<CompanyProfileEntity, Long> {
}
