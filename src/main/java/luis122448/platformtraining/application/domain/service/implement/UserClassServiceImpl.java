package luis122448.platformtraining.application.domain.service.implement;

import luis122448.platformtraining.application.domain.model.UserClassModel;
import luis122448.platformtraining.application.domain.service.service.CommentService;
import luis122448.platformtraining.application.domain.service.service.UserClassService;
import luis122448.platformtraining.application.persistence.dto.UserClassDTO;
import luis122448.platformtraining.application.persistence.entity.ClassEntity;
import luis122448.platformtraining.application.persistence.entity.UserClassEntity;
import luis122448.platformtraining.application.persistence.entity.UserCourseEntity;
import luis122448.platformtraining.application.persistence.entity.enums.TypeClassEnum;
import luis122448.platformtraining.application.persistence.entity.key.ClassKey;
import luis122448.platformtraining.application.persistence.entity.key.UserClassKey;
import luis122448.platformtraining.application.persistence.entity.key.UserCourseKey;
import luis122448.platformtraining.application.persistence.mapper.TeacherMapper;
import luis122448.platformtraining.application.persistence.mapper.UserClassMapper;
import luis122448.platformtraining.application.persistence.repository.ClassRepository;
import luis122448.platformtraining.application.persistence.repository.TeacherRepository;
import luis122448.platformtraining.application.persistence.repository.UserClassRepository;
import luis122448.platformtraining.application.persistence.repository.UserCourseRepository;
import luis122448.platformtraining.security.application.domain.componnet.SecurityContextInitializer;
import luis122448.platformtraining.util.exception.GenericListServiceException;
import luis122448.platformtraining.util.exception.GenericObjectServiceException;
import luis122448.platformtraining.util.object.api.ApiResponseList;
import luis122448.platformtraining.util.object.api.ApiResponseObject;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.*;

import static luis122448.platformtraining.application.domain.constant.ErrorMessages.*;

@Service
public class UserClassServiceImpl implements UserClassService {

    private final UserClassRepository userClassRepository;
    private final UserCourseRepository userCourseRepository;
    private final TeacherRepository teacherRepository;
    private final ClassRepository classRepository;
    private final CommentService commentService;
    private final UserClassMapper userClassMapper;
    private final TeacherMapper teacherMapper;
    private final SecurityContextInitializer securityContextInitializer;

    public UserClassServiceImpl(UserClassRepository userClassRepository, UserCourseRepository userCourseRepository, TeacherRepository teacherRepository, ClassRepository classRepository, CommentService commentService, UserClassMapper userClassMapper, TeacherMapper teacherMapper, SecurityContextInitializer securityContextInitializer) {
        this.userClassRepository = userClassRepository;
        this.userCourseRepository = userCourseRepository;
        this.teacherRepository = teacherRepository;
        this.classRepository = classRepository;
        this.commentService = commentService;
        this.userClassMapper = userClassMapper;
        this.teacherMapper = teacherMapper;
        this.securityContextInitializer = securityContextInitializer;
    }

    @Override
    public ApiResponseList<UserClassModel> findByCourse(Long idCourse) throws GenericListServiceException {
        Long idCompany = securityContextInitializer.getIdCompany();
        Long idUser = securityContextInitializer.getIdUser();
        List<UserClassModel> userClassModelList = this.userClassMapper.toUserClassModelList(this.userClassRepository.findByIdCourse(idCompany, idUser, idCourse));
        return new ApiResponseList<UserClassModel>(Optional.of(userClassModelList));
    }

    @Override
    public ApiResponseObject<UserClassModel> findByClass(Long idClass) throws GenericObjectServiceException, GenericListServiceException {
        Long idCompany = securityContextInitializer.getIdCompany();
        Long idUser = securityContextInitializer.getIdUser();
        UserClassModel userClassModel = this.userClassMapper.toUserClassModel(this.userClassRepository.findByIdClass(idCompany, idUser, idClass).orElseThrow(
                () -> new GenericObjectServiceException(CLASS_NOT_FOUND_MESSAGE, String.format(USER_CLASS_NOT_FOUND, idUser, idClass))
        ));
        userClassModel.setTeacherModel(this.teacherMapper.toTeacherModel(this.teacherRepository.findByIdClass(idCompany, idClass).orElseThrow(
                () -> new GenericObjectServiceException(TEACHER_NOT_FOUND_MESSAGE, String.format(TEACHER_CLASS_NOT_FOUND, idClass))
        )));
        userClassModel.setCommentModelList(this.commentService.findByIdClass(idClass).getList().orElse(new ArrayList<>()));
        return new ApiResponseObject<UserClassModel>(Optional.of(userClassModel));
    }

    @Override
    public ApiResponseObject<UserClassModel> save(Long idClass, Long idUser) throws GenericObjectServiceException {
        Long idCompany = securityContextInitializer.getIdCompany();
        UserClassKey key = new UserClassKey(idCompany, idUser, idClass);
        // Never overwrite existing progress
        if (!this.userClassRepository.existsById(key)) {
            this.userClassRepository.save(newUserClass(idCompany, idUser, idClass, securityContextInitializer.getIdUser()));
        }
        return new ApiResponseObject<UserClassModel>(Optional.of(UserClassModel.builder().idClass(idClass).build()));
    }

    @Override
    public ApiResponseList<UserClassModel> generateByCourse(Long idCourse, Long idUser) throws GenericListServiceException {
        return generateByCourse(securityContextInitializer.getIdCompany(), idCourse, idUser);
    }

    @Override
    @Transactional
    public ApiResponseList<UserClassModel> generateByCourse(Long idCompany, Long idCourse, Long idUser) {
        Set<Long> existing = this.userClassRepository.findIdClassByUser(idCompany, idUser);
        List<UserClassModel> userClassModelList = new ArrayList<>();
        List<UserClassEntity> toInsert = new ArrayList<>();
        for (ClassEntity classEntity : this.classRepository.findByIdCourse(idCompany, idCourse)) {
            if (!existing.contains(classEntity.getIdClass())) {
                toInsert.add(newUserClass(idCompany, idUser, classEntity.getIdClass(), idUser));
            }
            userClassModelList.add(UserClassModel.builder().idClass(classEntity.getIdClass()).build());
        }
        this.userClassRepository.saveAll(toInsert);
        return new ApiResponseList<UserClassModel>(Optional.of(userClassModelList));
    }

    private UserClassEntity newUserClass(Long idCompany, Long idUser, Long idClass, Long userRegister) {
        UserClassEntity userClassEntity = UserClassEntity.builder()
                .idCompany(idCompany)
                .idUser(idUser)
                .idClass(idClass)
                .userRegister(userRegister)
                .registerDate(LocalDate.now())
                .locked(false)
                .begin(false)
                .progress(false)
                .finalized(false)
                .advance(BigDecimal.valueOf(0.00))
                .requiredTime(BigDecimal.valueOf(0.00))
                .lastPositionSeconds(BigDecimal.ZERO)
                .watchedRanges(new ArrayList<>())
                .watchedSeconds(BigDecimal.ZERO)
                .build();
        userClassEntity.setStatus("Y");
        return userClassEntity;
    }

    /**
     * Legacy PUT /users-class: only the resume position (requiredTime) and the locked flag are accepted.
     * Percent and completion are no longer taken from the client: the player reports watched ranges to
     * POST /users-class/progress and the backend computes them (ProgressServiceImpl).
     */
    @Override
    @Transactional
    public ApiResponseObject<UserClassModel> update(Long idClass, UserClassModel userClassModel) throws GenericObjectServiceException {
        Long idCompany = securityContextInitializer.getIdCompany();
        Long idUser = securityContextInitializer.getIdUser();
        Long targetClass = idClass != null ? idClass : userClassModel.getIdClass();
        if (targetClass == null) {
            throw new GenericObjectServiceException("idClass es obligatorio");
        }
        UserClassEntity userClassEntity = this.userClassRepository.findById(new UserClassKey(idCompany, idUser, targetClass)).orElseThrow(
                () -> new GenericObjectServiceException(CLASS_NOT_FOUND_MESSAGE, String.format(USER_CLASS_NOT_FOUND, idUser, targetClass))
        );
        if (userClassModel.getLocked() != null) {
            userClassEntity.setLocked(userClassModel.getLocked());
        }
        BigDecimal position = userClassModel.getLastPositionSeconds() != null ? userClassModel.getLastPositionSeconds() : userClassModel.getRequiredTime();
        if (position != null) {
            position = position.max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);
            userClassEntity.setRequiredTime(position);
            userClassEntity.setLastPositionSeconds(position);
        }
        this.userClassRepository.save(userClassEntity);
        return new ApiResponseObject<UserClassModel>(Optional.of(this.userClassMapper.toUserClassModel(
                this.userClassRepository.findByIdClass(idCompany, idUser, targetClass).orElseThrow())));
    }

}
