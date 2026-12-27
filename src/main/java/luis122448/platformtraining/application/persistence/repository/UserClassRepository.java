package luis122448.platformtraining.application.persistence.repository;

import luis122448.platformtraining.application.persistence.dto.UserClassDTO;
import luis122448.platformtraining.application.persistence.dto.UserLessonProgressDTO;
import luis122448.platformtraining.application.persistence.entity.UserClassEntity;
import luis122448.platformtraining.application.persistence.entity.key.UserClassKey;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Set;
import java.util.Optional;

public interface UserClassRepository extends JpaRepository<UserClassEntity, UserClassKey> {

    @Query(value = "SELECT new luis122448.platformtraining.application.persistence.dto.UserClassDTO(" +
            "u.idCompany,u.idUser,u.idClass,c.idCourse,c.typeClass,c.position,c.title,c.description,c.markdownContent,c.urlImage,c.idVideo,c.urlVideo,c.duration,c.videoSource,c.idMediaVideo," +
            "u.locked,u.begin,u.progress,u.finalized,u.advance,u.requiredTime," +
            "u.lastPositionSeconds,u.watchedRanges,u.watchedSeconds,u.completedAt,u.lastWatchedAt) " +
            "FROM UserClassEntity u " +
            "INNER JOIN ClassEntity c ON c.idCompany = u.idCompany AND c.idCourse = :idCourse AND c.idClass = u.idClass " +
            "WHERE u.idCompany = :idCompany AND u.idUser = :idUser AND u.status = 'Y' AND c.status = 'Y' " +
            "ORDER BY c.position")
    List<UserClassDTO> findByIdCourse(@Param("idCompany") Long idCompany, @Param("idUser") Long idUser, @Param("idCourse") Long idCourse);

    @Query(value = "SELECT new luis122448.platformtraining.application.persistence.dto.UserClassDTO(" +
            "u.idCompany,u.idUser,u.idClass,c.idCourse,c.typeClass,c.position,c.title,c.description,c.markdownContent,c.urlImage,c.idVideo,c.urlVideo,c.duration,c.videoSource,c.idMediaVideo," +
            "u.locked,u.begin,u.progress,u.finalized,u.advance,u.requiredTime," +
            "u.lastPositionSeconds,u.watchedRanges,u.watchedSeconds,u.completedAt,u.lastWatchedAt) " +
            "FROM UserClassEntity u " +
            "INNER JOIN ClassEntity c ON c.idCompany = u.idCompany AND c.idClass = u.idClass " +
            "WHERE u.idCompany = :idCompany AND u.idUser = :idUser AND u.idClass = :idClass AND u.status = 'Y'")
    Optional<UserClassDTO> findByIdClass(@Param("idCompany") Long idCompany, @Param("idUser") Long idUser, @Param("idClass") Long idClass);


    // Row lock: concurrent progress saves (interval + pagehide) merge ranges one after the other
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT u FROM UserClassEntity u WHERE u.idCompany = :idCompany AND u.idUser = :idUser AND u.idClass = :idClass AND u.status = 'Y'")
    Optional<UserClassEntity> findForUpdate(@Param("idCompany") Long idCompany, @Param("idUser") Long idUser, @Param("idClass") Long idClass);

    @Query("SELECT u.idClass FROM UserClassEntity u WHERE u.idCompany = :idCompany AND u.idUser = :idUser")
    Set<Long> findIdClassByUser(@Param("idCompany") Long idCompany, @Param("idUser") Long idUser);

    @Query("SELECT u FROM UserClassEntity u " +
            "INNER JOIN ClassEntity c ON c.idCompany = u.idCompany AND c.idClass = u.idClass " +
            "WHERE u.idCompany = :idCompany AND u.idUser = :idUser AND c.idCourse = :idCourse AND u.status = 'Y' AND c.status = 'Y'")
    List<UserClassEntity> findEntitiesByIdCourse(@Param("idCompany") Long idCompany, @Param("idUser") Long idUser, @Param("idCourse") Long idCourse);


    // Every lesson of the user's active courses (home summary): module/course/class order
    @Query("SELECT new luis122448.platformtraining.application.persistence.dto.UserLessonProgressDTO(" +
            "co.idModule,co.idCourse,co.title,u.idClass,c.typeClass,c.position,c.title,c.urlImage,c.duration," +
            "u.begin,u.progress,u.finalized,u.advance,u.lastPositionSeconds,u.lastWatchedAt) " +
            "FROM UserClassEntity u " +
            "INNER JOIN ClassEntity c ON c.idCompany = u.idCompany AND c.idClass = u.idClass " +
            "INNER JOIN CourseEntity co ON co.idCompany = c.idCompany AND co.idCourse = c.idCourse " +
            "INNER JOIN UserCourseEntity uc ON uc.idCompany = u.idCompany AND uc.idUser = u.idUser AND uc.idCourse = co.idCourse " +
            "WHERE u.idCompany = :idCompany AND u.idUser = :idUser AND u.status = 'Y' AND c.status = 'Y' AND co.status = 'Y' AND uc.status = 'Y' " +
            "ORDER BY co.idModule, co.idCourse, c.position")
    List<UserLessonProgressDTO> findLessonsByUser(@Param("idCompany") Long idCompany, @Param("idUser") Long idUser);

}
