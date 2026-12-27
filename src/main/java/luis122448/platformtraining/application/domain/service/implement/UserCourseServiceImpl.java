package luis122448.platformtraining.application.domain.service.implement;

import luis122448.platformtraining.application.domain.model.UserClassModel;
import luis122448.platformtraining.application.domain.model.UserCourseModel;
import luis122448.platformtraining.application.domain.service.service.UserClassService;
import luis122448.platformtraining.application.domain.service.service.UserCourseService;
import luis122448.platformtraining.application.persistence.entity.CourseEntity;
import luis122448.platformtraining.application.persistence.entity.UserCourseEntity;
import luis122448.platformtraining.application.persistence.entity.key.CourseKey;
import luis122448.platformtraining.application.persistence.entity.key.UserCourseKey;
import luis122448.platformtraining.application.persistence.mapper.TeacherMapper;
import luis122448.platformtraining.application.persistence.mapper.UserCourseMapper;
import luis122448.platformtraining.application.persistence.repository.CourseRepository;
import luis122448.platformtraining.application.persistence.repository.TeacherRepository;
import luis122448.platformtraining.application.persistence.repository.UserCourseRepository;
import luis122448.platformtraining.security.application.domain.componnet.SecurityContextInitializer;
import luis122448.platformtraining.util.exception.GenericListServiceException;
import luis122448.platformtraining.util.exception.GenericObjectServiceException;
import luis122448.platformtraining.util.object.api.ApiResponseList;
import luis122448.platformtraining.util.object.api.ApiResponseObject;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import static luis122448.platformtraining.application.domain.constant.ErrorMessages.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;

@Service
public class UserCourseServiceImpl implements UserCourseService {

    private final UserCourseRepository userCourseRepository;
    private final CourseRepository courseRepository;
    private final UserCourseMapper userCourseMapper;
    private final TeacherRepository teacherRepository;
    private final TeacherMapper teacherMapper;
    private final UserClassService userClassService;
    private final SecurityContextInitializer securityContextInitializer;

    public UserCourseServiceImpl(UserCourseRepository userCourseRepository, CourseRepository courseRepository, UserCourseMapper userCourseMapper, TeacherRepository teacherRepository, TeacherMapper teacherMapper, UserClassService userClassService, SecurityContextInitializer securityContextInitializer) {
        this.userCourseRepository = userCourseRepository;
        this.courseRepository = courseRepository;
        this.userCourseMapper = userCourseMapper;
        this.teacherRepository = teacherRepository;
        this.teacherMapper = teacherMapper;
        this.userClassService = userClassService;
        this.securityContextInitializer = securityContextInitializer;
    }

    @Override
    public ApiResponseList<UserCourseModel> findByModule(Long idModule) throws GenericListServiceException {
        Long idCompany = securityContextInitializer.getIdCompany();
        Long idUser = securityContextInitializer.getIdUser();
        List<UserCourseModel> userCourseModelList = this.userCourseMapper.toUserCourseModelList(this.userCourseRepository.findByIdModule(idCompany, idUser, idModule));
        return new ApiResponseList<UserCourseModel>(Optional.of(userCourseModelList));
    }

    @Override
    public ApiResponseObject<UserCourseModel> findByCourse(Long idCourse) throws GenericObjectServiceException, GenericListServiceException {
        Long idCompany = securityContextInitializer.getIdCompany();
        Long idUser = securityContextInitializer.getIdUser();
        CourseEntity courseEntity = this.courseRepository.findById(new CourseKey(idCompany, idCourse)).orElseThrow(
                () -> new GenericObjectServiceException(COURSE_NOT_FOUND_MESSAGE, "COURSE [" + idCourse + "] NOT EXISTS")
        );
        UserCourseModel userCourseModel = this.userCourseMapper.toUserCourseModel(this.userCourseRepository.findByIdCourse(idCompany, idUser, idCourse).orElseThrow(
                () -> new GenericObjectServiceException(COURSE_NOT_FOUND_MESSAGE, String.format(USER_COURSE_NOT_FOUND, idUser, idCourse))
        ));
        userCourseModel.setDescription(courseEntity.getDescription());
        userCourseModel.setMarkdownContent(courseEntity.getMarkdownContent());
        userCourseModel.setTeacherModel(this.teacherMapper.toTeacherModel(this.teacherRepository.findByIdCourse(idCompany, idCourse).orElseThrow(
                () -> new GenericObjectServiceException(TEACHER_NOT_FOUND_MESSAGE, "TEACHER OF COURSE [" + idCourse + "] NOT EXISTS"))));
        List<UserClassModel> userClassModelList = this.userClassService.findByCourse(idCourse).getList().orElseThrow();
        userCourseModel.setUserClassModelList(userClassModelList);
        return new ApiResponseObject<UserCourseModel>(Optional.of(userCourseModel));
    }

    @Override
    public ApiResponseObject<UserCourseModel> save(Long idCourse, Long idUser) throws GenericObjectServiceException {
        Long idCompany = securityContextInitializer.getIdCompany();
        // Never overwrite existing progress
        if (!this.userCourseRepository.existsById(new UserCourseKey(idCompany, idUser, idCourse))) {
            this.userCourseRepository.save(newUserCourse(idCompany, idUser, idCourse, securityContextInitializer.getIdUser()));
        }
        return new ApiResponseObject<UserCourseModel>(Optional.of(UserCourseModel.builder().idCourse(idCourse).build()));
    }

    @Override
    public ApiResponseList<UserCourseModel> generateAll(Long idModule, Long idUser) throws GenericListServiceException {
        return generateAll(securityContextInitializer.getIdCompany(), idModule, idUser);
    }

    @Override
    @Transactional
    public ApiResponseList<UserCourseModel> generateAll(Long idCompany, Long idModule, Long idUser) {
        Set<Long> existing = this.userCourseRepository.findIdCourseByUser(idCompany, idUser);
        List<UserCourseModel> userCourseModelList = new ArrayList<>();
        List<UserCourseEntity> toInsert = new ArrayList<>();
        for (CourseEntity courseEntity : this.courseRepository.findByIdModule(idCompany, idModule)) {
            if (!existing.contains(courseEntity.getIdCourse())) {
                toInsert.add(newUserCourse(idCompany, idUser, courseEntity.getIdCourse(), idUser));
            }
            userCourseModelList.add(UserCourseModel.builder().idCourse(courseEntity.getIdCourse()).build());
        }
        this.userCourseRepository.saveAll(toInsert);
        return new ApiResponseList<UserCourseModel>(Optional.of(userCourseModelList));
    }

    private UserCourseEntity newUserCourse(Long idCompany, Long idUser, Long idCourse, Long userRegister) {
        UserCourseEntity userCourseEntity = UserCourseEntity.builder()
                .idCompany(idCompany)
                .idUser(idUser)
                .idCourse(idCourse)
                .userRegister(userRegister)
                .registerDate(LocalDate.now())
                .locked(false)
                .begin(false)
                .progress(false)
                .finalized(false)
                .advance(BigDecimal.valueOf(0.00))
                .requiredTime(BigDecimal.valueOf(0.00))
                .build();
        userCourseEntity.setStatus("Y");
        return userCourseEntity;
    }

    @Override
    public ApiResponseObject<UserCourseModel> update(Long idCourse, UserCourseModel userCourseModel) throws GenericObjectServiceException {
        this.userCourseRepository.findById(new UserCourseKey(securityContextInitializer.getIdCompany(), securityContextInitializer.getIdUser(), idCourse)).orElseThrow(
                () -> new GenericObjectServiceException(COURSE_NOT_FOUND_MESSAGE, String.format(USER_COURSE_NOT_FOUND, securityContextInitializer.getIdUser(), idCourse))
        );
        return new ApiResponseObject<UserCourseModel>(Optional.empty());
    }
}
