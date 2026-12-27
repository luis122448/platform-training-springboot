package luis122448.platformtraining.application.persistence.repository;

import luis122448.platformtraining.application.persistence.entity.UserModuleEntity;
import luis122448.platformtraining.application.persistence.entity.key.UserModuleKey;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserModuleRepository extends JpaRepository<UserModuleEntity, UserModuleKey> {
}
