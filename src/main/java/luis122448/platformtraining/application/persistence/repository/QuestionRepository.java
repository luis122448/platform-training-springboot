package luis122448.platformtraining.application.persistence.repository;

import luis122448.platformtraining.application.persistence.entity.QuestionEntity;
import luis122448.platformtraining.application.persistence.entity.key.QuestionKey;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface QuestionRepository extends JpaRepository<QuestionEntity, QuestionKey> {

    @Query("SELECT q FROM QuestionEntity q WHERE q.idCompany = :idCompany AND q.idExam = :idExam ORDER BY q.position ASC, q.idQuestion ASC")
    List<QuestionEntity> findByIdExam(@Param("idCompany") Long idCompany, @Param("idExam") Long idExam);
}
