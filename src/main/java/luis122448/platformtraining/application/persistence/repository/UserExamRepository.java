package luis122448.platformtraining.application.persistence.repository;

import luis122448.platformtraining.application.persistence.entity.UserExamEntity;
import luis122448.platformtraining.application.persistence.entity.key.UserExamKey;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface UserExamRepository extends JpaRepository<UserExamEntity, UserExamKey> {

    @Query("SELECT COALESCE(MAX(u.attempt), 0) FROM UserExamEntity u " +
            "WHERE u.idCompany = :idCompany AND u.idUser = :idUser AND u.idExam = :idExam")
    Integer findLastAttempt(@Param("idCompany") Long idCompany, @Param("idUser") Long idUser, @Param("idExam") Long idExam);

    @Query("SELECT u FROM UserExamEntity u " +
            "WHERE u.idCompany = :idCompany AND u.idUser = :idUser AND u.idExam = :idExam " +
            "ORDER BY u.attempt DESC")
    List<UserExamEntity> findByUserAndExam(@Param("idCompany") Long idCompany, @Param("idUser") Long idUser, @Param("idExam") Long idExam);

    @Query("SELECT COUNT(u) > 0 FROM UserExamEntity u " +
            "WHERE u.idCompany = :idCompany AND u.idUser = :idUser AND u.idExam = :idExam AND u.approved = true")
    boolean existsApproved(@Param("idCompany") Long idCompany, @Param("idUser") Long idUser, @Param("idExam") Long idExam);
}
