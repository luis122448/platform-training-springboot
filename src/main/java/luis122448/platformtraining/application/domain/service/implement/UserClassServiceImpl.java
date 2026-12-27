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

    // Dividers are not real lessons and don't count for course progress
    private static final Set<TypeClassEnum> NON_LESSON_TYPES = EnumSet.of(TypeClassEnum.TAG, TypeClassEnum.SEPARATOR);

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
                .build();
        userClassEntity.setStatus("Y");
        return userClassEntity;
    }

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

        // Progress only moves forward: view flags from the player (isShow/isComplete) are merged in
        boolean shown = Boolean.TRUE.equals(userClassModel.getIsShow());
        boolean completed = Boolean.TRUE.equals(userClassModel.getIsComplete());
        boolean begin = isTrue(userClassEntity.getBegin()) || isTrue(userClassModel.getBegin()) || shown || completed;
        boolean progress = isTrue(userClassEntity.getProgress()) || isTrue(userClassModel.getProgress()) || shown;
        boolean finalized = isTrue(userClassEntity.getFinalized()) || isTrue(userClassModel.getFinalized()) || completed;

        if (userClassModel.getLocked() != null) {
            userClassEntity.setLocked(userClassModel.getLocked());
        }
        userClassEntity.setBegin(begin);
        userClassEntity.setProgress(progress);
        userClassEntity.setFinalized(finalized);
        if (begin && userClassEntity.getStartDate() == null) {
            userClassEntity.setStartDate(LocalDate.now());
        }
        if (finalized && userClassEntity.getEndDate() == null) {
            userClassEntity.setEndDate(LocalDate.now());
        }
        // advance = percent watched (0-100), never decreases
        BigDecimal advance = finalized ? BigDecimal.valueOf(100)
                : clampPercent(max(userClassEntity.getAdvance(), userClassModel.getAdvance()));
        userClassEntity.setAdvance(advance);
        // requiredTime is the video resume position (seconds): last value wins
        if (userClassModel.getRequiredTime() != null) {
            userClassEntity.setRequiredTime(userClassModel.getRequiredTime().max(BigDecimal.ZERO));
        }
        this.userClassRepository.save(userClassEntity);

        this.classRepository.findById(new ClassKey(idCompany, targetClass))
                .ifPresent(classEntity -> refreshCourseProgress(idCompany, idUser, classEntity.getIdCourse()));

        return new ApiResponseObject<UserClassModel>(Optional.of(this.userClassMapper.toUserClassModel(
                this.userClassRepository.findByIdClass(idCompany, idUser, targetClass).orElseThrow())));
    }

    // Course progress = finalized lessons / total lessons
    private void refreshCourseProgress(Long idCompany, Long idUser, Long idCourse) {
        Optional<UserCourseEntity> userCourse = this.userCourseRepository.findById(new UserCourseKey(idCompany, idUser, idCourse));
        if (userCourse.isEmpty()) {
            return;
        }
        List<UserClassDTO> lessons = this.userClassRepository.findByIdCourse(idCompany, idUser, idCourse).stream()
                .filter(dto -> !NON_LESSON_TYPES.contains(dto.getTypeClass()))
                .toList();
        if (lessons.isEmpty()) {
            return;
        }
        long done = lessons.stream().filter(dto -> isTrue(dto.getFinalized())).count();
        UserCourseEntity userCourseEntity = userCourse.get();
        boolean anyStarted = lessons.stream().anyMatch(dto -> isTrue(dto.getBegin()) || isTrue(dto.getProgress()) || isTrue(dto.getFinalized()));
        userCourseEntity.setBegin(isTrue(userCourseEntity.getBegin()) || anyStarted);
        userCourseEntity.setProgress(isTrue(userCourseEntity.getProgress()) || anyStarted);
        userCourseEntity.setFinalized(done == lessons.size());
        userCourseEntity.setAdvance(BigDecimal.valueOf(done * 100.0 / lessons.size()).setScale(2, RoundingMode.HALF_UP));
        if (anyStarted && userCourseEntity.getStartDate() == null) {
            userCourseEntity.setStartDate(LocalDate.now());
        }
        if (done == lessons.size() && userCourseEntity.getEndDate() == null) {
            userCourseEntity.setEndDate(LocalDate.now());
        }
        this.userCourseRepository.save(userCourseEntity);
    }

    private static boolean isTrue(Boolean value) {
        return Boolean.TRUE.equals(value);
    }

    private static BigDecimal clampPercent(BigDecimal value) {
        if (value == null) return BigDecimal.ZERO;
        return value.max(BigDecimal.ZERO).min(BigDecimal.valueOf(100));
    }

    private static BigDecimal max(BigDecimal current, BigDecimal incoming) {
        if (incoming == null) return current;
        if (current == null) return incoming;
        return current.max(incoming);
    }

}
