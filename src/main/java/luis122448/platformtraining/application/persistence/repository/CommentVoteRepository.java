package luis122448.platformtraining.application.persistence.repository;

import luis122448.platformtraining.application.persistence.entity.CommentVoteEntity;
import luis122448.platformtraining.application.persistence.entity.key.CommentVoteKey;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface CommentVoteRepository extends JpaRepository<CommentVoteEntity, CommentVoteKey> {

    List<CommentVoteEntity> findByIdCompanyAndIdUserAndIdCommentIn(Long idCompany, Long idUser, Collection<Long> idComments);
}
