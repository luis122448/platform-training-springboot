package luis122448.platformtraining.components;

import lombok.extern.slf4j.Slf4j;
import luis122448.platformtraining.application.domain.model.UserCourseModel;
import luis122448.platformtraining.application.domain.service.service.UserClassService;
import luis122448.platformtraining.application.domain.service.service.UserCourseService;
import luis122448.platformtraining.application.persistence.entity.ModuleEntity;
import luis122448.platformtraining.application.persistence.repository.ModuleRepository;
import org.springframework.stereotype.Component;

/**
 * Registers the progress rows (tbl_user_course / tbl_user_class) a user needs to follow
 * every active module of the company. Idempotent: only missing rows are inserted and
 * existing progress is never touched. Invoked lazily after a successful login.
 */
@Slf4j
@Component
public class RegisterUserInit {

    private final ModuleRepository moduleRepository;
    private final UserCourseService userCourseService;
    private final UserClassService userClassService;

    public RegisterUserInit(ModuleRepository moduleRepository, UserCourseService userCourseService, UserClassService userClassService) {
        this.moduleRepository = moduleRepository;
        this.userCourseService = userCourseService;
        this.userClassService = userClassService;
    }

    public void registerUserProgress(Long idCompany, Long idUser) {
        try {
            for (ModuleEntity module : this.moduleRepository.findByIdCompanyAndStatus(idCompany, "Y")) {
                this.userCourseService.generateAll(idCompany, module.getIdModule(), idUser).getList()
                        .ifPresent(courses -> courses.stream()
                                .map(UserCourseModel::getIdCourse)
                                .forEach(idCourse -> this.userClassService.generateByCourse(idCompany, idCourse, idUser)));
            }
        } catch (RuntimeException e) {
            // Never block a login because of progress bookkeeping
            log.error("Could not register progress rows for user {}/{}: {}", idCompany, idUser, e.getMessage());
        }
    }

}
