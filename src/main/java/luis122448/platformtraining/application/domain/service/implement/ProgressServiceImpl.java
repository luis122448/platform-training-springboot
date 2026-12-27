package luis122448.platformtraining.application.domain.service.implement;

import luis122448.platformtraining.application.domain.model.ClassProgressModel;
import luis122448.platformtraining.application.domain.model.ProgressSummaryModel;
import luis122448.platformtraining.application.domain.model.UserClassModel;
import luis122448.platformtraining.application.domain.progress.WatchedRanges;
import luis122448.platformtraining.application.domain.service.service.ProgressService;
import luis122448.platformtraining.application.persistence.dto.UserClassDTO;
import luis122448.platformtraining.application.persistence.dto.UserCourseDTO;
import luis122448.platformtraining.application.persistence.dto.UserLessonProgressDTO;
import luis122448.platformtraining.application.persistence.entity.ClassEntity;
import luis122448.platformtraining.application.persistence.entity.ModuleEntity;
import luis122448.platformtraining.application.persistence.entity.UserClassEntity;
import luis122448.platformtraining.application.persistence.entity.UserCourseEntity;
import luis122448.platformtraining.application.persistence.entity.UserModuleEntity;
import luis122448.platformtraining.application.persistence.entity.enums.TypeClassEnum;
import luis122448.platformtraining.application.persistence.entity.key.ClassKey;
import luis122448.platformtraining.application.persistence.entity.key.CourseKey;
import luis122448.platformtraining.application.persistence.entity.key.UserClassKey;
import luis122448.platformtraining.application.persistence.entity.key.UserCourseKey;
import luis122448.platformtraining.application.persistence.entity.key.UserModuleKey;
import luis122448.platformtraining.application.persistence.mapper.UserClassMapper;
import luis122448.platformtraining.application.persistence.repository.ClassRepository;
import luis122448.platformtraining.application.persistence.repository.CourseRepository;
import luis122448.platformtraining.application.persistence.repository.ModuleRepository;
import luis122448.platformtraining.application.persistence.repository.UserClassRepository;
import luis122448.platformtraining.application.persistence.repository.UserCourseRepository;
import luis122448.platformtraining.application.persistence.repository.UserModuleRepository;
import luis122448.platformtraining.security.application.domain.componnet.SecurityContextInitializer;
import luis122448.platformtraining.util.exception.GenericObjectServiceException;
import luis122448.platformtraining.util.object.api.ApiResponseObject;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

import static luis122448.platformtraining.application.domain.constant.ErrorMessages.*;

/**
 * Viewing progress rules (single place):
 * <ul>
 *   <li>Class: percent = merged watched seconds / duration (tbl_class.duration, or the player's duration when
 *       unknown), clamped to 0-100. At >= 90 % the class is completed (finalized) and its percent becomes 100.
 *       Progress never goes back; the resume position follows the last report.</li>
 *   <li>Course: average percent of its lessons (every class type except TAG/SEPARATOR dividers);
 *       completed when every lesson is completed.</li>
 *   <li>Module: average percent of its courses; completed when every course is completed.</li>
 *   <li>Status shown by the UI: not started (nothing watched), in progress, completed.</li>
 * </ul>
 */
@Service
public class ProgressServiceImpl implements ProgressService {

    public static final Set<TypeClassEnum> NON_LESSON_TYPES = EnumSet.of(TypeClassEnum.TAG, TypeClassEnum.SEPARATOR);
    public static final double COMPLETION_RATIO = 0.90;
    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    private final UserClassRepository userClassRepository;
    private final UserCourseRepository userCourseRepository;
    private final UserModuleRepository userModuleRepository;
    private final ClassRepository classRepository;
    private final CourseRepository courseRepository;
    private final ModuleRepository moduleRepository;
    private final UserClassMapper userClassMapper;
    private final SecurityContextInitializer securityContextInitializer;

    public ProgressServiceImpl(UserClassRepository userClassRepository, UserCourseRepository userCourseRepository, UserModuleRepository userModuleRepository, ClassRepository classRepository, CourseRepository courseRepository, ModuleRepository moduleRepository, UserClassMapper userClassMapper, SecurityContextInitializer securityContextInitializer) {
        this.userClassRepository = userClassRepository;
        this.userCourseRepository = userCourseRepository;
        this.userModuleRepository = userModuleRepository;
        this.classRepository = classRepository;
        this.courseRepository = courseRepository;
        this.moduleRepository = moduleRepository;
        this.userClassMapper = userClassMapper;
        this.securityContextInitializer = securityContextInitializer;
    }

    // ------------------------------------------------------------------ class progress

    @Override
    @Transactional
    public ApiResponseObject<UserClassModel> saveProgress(ClassProgressModel request) throws GenericObjectServiceException {
        Long idCompany = securityContextInitializer.getIdCompany();
        Long idUser = securityContextInitializer.getIdUser();
        Long idClass = request.getIdClass();
        if (idClass == null) {
            throw new GenericObjectServiceException("idClass es obligatorio");
        }
        ClassEntity classEntity = this.classRepository.findById(new ClassKey(idCompany, idClass))
                .filter(c -> "Y".equals(c.getStatus()) && !NON_LESSON_TYPES.contains(c.getTypeClass()))
                .orElseThrow(() -> new GenericObjectServiceException(CLASS_NOT_FOUND_MESSAGE, String.format(CLASS_NOT_FOUND, idClass)));
        UserClassEntity entity = this.userClassRepository.findForUpdate(idCompany, idUser, idClass)
                .orElseThrow(() -> new GenericObjectServiceException(CLASS_NOT_FOUND_MESSAGE, String.format(USER_CLASS_NOT_FOUND, idUser, idClass)));

        double duration = classEntity.getDuration() != null && classEntity.getDuration() > 0
                ? classEntity.getDuration()
                : positive(request.getDuration());

        List<double[]> stored = WatchedRanges.fromJson(entity.getWatchedRanges());
        List<double[]> merged = WatchedRanges.merge(stored, WatchedRanges.sanitize(request.getWatchedRanges(), duration));
        double watched = WatchedRanges.total(merged);
        if (duration > 0) {
            watched = Math.min(watched, duration);
        }
        double position = positive(request.getCurrentTime());
        if (duration > 0) {
            position = Math.min(position, duration);
        }

        BigDecimal previousAdvance = zero(entity.getAdvance());
        boolean wasFinalized = Boolean.TRUE.equals(entity.getFinalized());
        boolean wasStarted = Boolean.TRUE.equals(entity.getBegin()) || Boolean.TRUE.equals(entity.getProgress());
        boolean completed = wasFinalized || (duration > 0 && watched >= duration * COMPLETION_RATIO);
        BigDecimal percent = duration > 0 ? BigDecimal.valueOf(watched * 100.0 / duration) : BigDecimal.ZERO;
        BigDecimal advance = completed ? HUNDRED : percent.max(previousAdvance).min(HUNDRED).setScale(2, RoundingMode.HALF_UP);
        boolean started = wasStarted || watched > 0 || position > 0 || completed;

        LocalDateTime now = LocalDateTime.now();
        entity.setWatchedRanges(WatchedRanges.toJson(merged));
        entity.setWatchedSeconds(BigDecimal.valueOf(watched).setScale(2, RoundingMode.HALF_UP));
        entity.setLastPositionSeconds(BigDecimal.valueOf(position).setScale(2, RoundingMode.HALF_UP));
        entity.setRequiredTime(entity.getLastPositionSeconds());
        entity.setAdvance(advance);
        entity.setBegin(started);
        entity.setProgress(started);
        entity.setFinalized(completed);
        entity.setLastWatchedAt(now);
        if (started && entity.getStartDate() == null) {
            entity.setStartDate(now.toLocalDate());
        }
        if (completed && !wasFinalized) {
            entity.setCompletedAt(now);
            entity.setEndDate(now.toLocalDate());
        }
        this.userClassRepository.save(entity);

        // Course/module only change when the class percent or status changed (cheap 10 s heartbeats)
        if (advance.compareTo(previousAdvance) != 0 || completed != wasFinalized || started != wasStarted) {
            refreshCourse(idCompany, idUser, classEntity.getIdCourse());
        }
        return new ApiResponseObject<>(Optional.of(this.userClassMapper.toUserClassModel(
                this.userClassRepository.findByIdClass(idCompany, idUser, idClass).orElseThrow())));
    }

    // ------------------------------------------------------------------ course / module

    @Override
    @Transactional
    public void refreshCourse(Long idCompany, Long idUser, Long idCourse) {
        Optional<UserCourseEntity> userCourse = this.userCourseRepository.findById(new UserCourseKey(idCompany, idUser, idCourse));
        if (userCourse.isEmpty()) {
            return;
        }
        List<UserClassDTO> lessons = this.userClassRepository.findByIdCourse(idCompany, idUser, idCourse).stream()
                .filter(dto -> !NON_LESSON_TYPES.contains(dto.getTypeClass()))
                .toList();
        UserCourseEntity course = userCourse.get();
        if (!lessons.isEmpty()) {
            long done = lessons.stream().filter(dto -> Boolean.TRUE.equals(dto.getFinalized())).count();
            boolean started = lessons.stream().anyMatch(ProgressServiceImpl::isStarted);
            BigDecimal advance = average(lessons.stream().map(ProgressServiceImpl::lessonPercent).toList());
            boolean finalized = done == lessons.size();
            course.setAdvance(advance);
            course.setBegin(started);
            course.setProgress(started);
            course.setFinalized(finalized);
            if (started && course.getStartDate() == null) {
                course.setStartDate(LocalDate.now());
            }
            course.setEndDate(finalized ? Optional.ofNullable(course.getEndDate()).orElse(LocalDate.now()) : null);
            this.userCourseRepository.save(course);
        }
        this.courseRepository.findById(new CourseKey(idCompany, idCourse))
                .ifPresent(c -> refreshModule(idCompany, idUser, c.getIdModule()));
    }

    private void refreshModule(Long idCompany, Long idUser, Long idModule) {
        if (idModule == null) {
            return;
        }
        List<UserCourseDTO> courses = this.userCourseRepository.findByIdModule(idCompany, idUser, idModule);
        UserModuleKey key = new UserModuleKey(idCompany, idUser, idModule);
        UserModuleEntity module = this.userModuleRepository.findById(key).orElseGet(() -> {
            UserModuleEntity m = new UserModuleEntity();
            m.setIdCompany(idCompany);
            m.setIdUser(idUser);
            m.setIdModule(idModule);
            m.setUserRegister(idUser);
            m.setRegisterDate(LocalDate.now());
            m.setLocked(false);
            m.setRequiredTime(BigDecimal.ZERO);
            m.setStatus("Y");
            return m;
        });
        boolean started = courses.stream().anyMatch(c -> Boolean.TRUE.equals(c.getBegin()) || Boolean.TRUE.equals(c.getProgress()));
        boolean finalized = !courses.isEmpty() && courses.stream().allMatch(c -> Boolean.TRUE.equals(c.getFinalized()));
        module.setAdvance(average(courses.stream().map(c -> zero(c.getAdvance())).toList()));
        module.setBegin(started);
        module.setProgress(started);
        module.setFinalized(finalized);
        if (started && module.getStartDate() == null) {
            module.setStartDate(LocalDate.now());
        }
        module.setEndDate(finalized ? Optional.ofNullable(module.getEndDate()).orElse(LocalDate.now()) : null);
        module.setUpdateAt(LocalDateTime.now());
        this.userModuleRepository.save(module);
    }

    // ------------------------------------------------------------------ home summary

    @Override
    public ApiResponseObject<ProgressSummaryModel> summary() {
        Long idCompany = securityContextInitializer.getIdCompany();
        Long idUser = securityContextInitializer.getIdUser();
        Set<Long> activeModules = this.moduleRepository.findByIdUser(idCompany, idUser).stream()
                .map(ModuleEntity::getIdModule).collect(Collectors.toCollection(LinkedHashSet::new));
        List<UserLessonProgressDTO> lessons = this.userClassRepository.findLessonsByUser(idCompany, idUser).stream()
                .filter(l -> activeModules.contains(l.getIdModule()) && !NON_LESSON_TYPES.contains(l.getTypeClass()))
                .toList();

        // module -> course -> lessons, in display order
        Map<Long, Map<Long, List<UserLessonProgressDTO>>> tree = new LinkedHashMap<>();
        activeModules.forEach(m -> tree.put(m, new LinkedHashMap<>()));
        for (UserLessonProgressDTO l : lessons) {
            tree.get(l.getIdModule()).computeIfAbsent(l.getIdCourse(), k -> new ArrayList<>()).add(l);
        }

        List<ProgressSummaryModel.ModuleProgress> modules = new ArrayList<>();
        int totalCourses = 0;
        for (Map.Entry<Long, Map<Long, List<UserLessonProgressDTO>>> m : tree.entrySet()) {
            List<ProgressSummaryModel.CourseProgress> courseList = m.getValue().entrySet().stream()
                    .map(c -> ProgressSummaryModel.CourseProgress.builder()
                            .idCourse(c.getKey())
                            .title(c.getValue().get(0).getCourseTitle())
                            .advance(average(c.getValue().stream().map(ProgressServiceImpl::lessonPercent).toList()))
                            .totalClasses(c.getValue().size())
                            .finishedClasses((int) c.getValue().stream().filter(l -> Boolean.TRUE.equals(l.getFinalized())).count())
                            .begin(c.getValue().stream().anyMatch(ProgressServiceImpl::isStarted))
                            .finalized(c.getValue().stream().allMatch(l -> Boolean.TRUE.equals(l.getFinalized())))
                            .build())
                    .toList();
            List<BigDecimal> courseAdvances = courseList.stream().map(ProgressSummaryModel.CourseProgress::getAdvance).toList();
            List<UserLessonProgressDTO> moduleLessons = m.getValue().values().stream().flatMap(List::stream).toList();
            totalCourses += m.getValue().size();
            modules.add(ProgressSummaryModel.ModuleProgress.builder()
                    .idModule(m.getKey())
                    .advance(average(courseAdvances))
                    .courses(m.getValue().size())
                    .totalClasses(moduleLessons.size())
                    .finishedClasses((int) moduleLessons.stream().filter(l -> Boolean.TRUE.equals(l.getFinalized())).count())
                    .begin(moduleLessons.stream().anyMatch(ProgressServiceImpl::isStarted))
                    .finalized(!moduleLessons.isEmpty() && moduleLessons.stream().allMatch(l -> Boolean.TRUE.equals(l.getFinalized())))
                    .courseList(courseList)
                    .build());
        }

        ProgressSummaryModel summary = ProgressSummaryModel.builder()
                .advance(average(lessons.stream().map(ProgressServiceImpl::lessonPercent).toList()))
                .totalClasses(lessons.size())
                .finishedClasses((int) lessons.stream().filter(l -> Boolean.TRUE.equals(l.getFinalized())).count())
                .totalCourses(totalCourses)
                .modules(modules)
                .resume(findResume(lessons))
                .build();
        return new ApiResponseObject<>(Optional.of(summary));
    }

    /**
     * 1) the most recently watched unfinished class; 2) after the most recently watched (finished) class, the next
     * unfinished one of its course; 3) the first unfinished class of a started course; 4) the first unfinished class.
     */
    private ProgressSummaryModel.ResumeClass findResume(List<UserLessonProgressDTO> lessons) {
        Comparator<UserLessonProgressDTO> byWatched = Comparator.comparing(UserLessonProgressDTO::getLastWatchedAt);
        Optional<UserLessonProgressDTO> inProgress = lessons.stream()
                .filter(l -> !Boolean.TRUE.equals(l.getFinalized()) && l.getLastWatchedAt() != null && isStarted(l))
                .max(byWatched);
        if (inProgress.isPresent()) {
            return toResume(inProgress.get(), true);
        }
        Optional<UserLessonProgressDTO> lastWatched = lessons.stream().filter(l -> l.getLastWatchedAt() != null).max(byWatched);
        if (lastWatched.isPresent()) {
            int index = lessons.indexOf(lastWatched.get());
            Long idCourse = lastWatched.get().getIdCourse();
            for (int i = index + 1; i < lessons.size() && Objects.equals(lessons.get(i).getIdCourse(), idCourse); i++) {
                if (!Boolean.TRUE.equals(lessons.get(i).getFinalized())) {
                    return toResume(lessons.get(i), true);
                }
            }
        }
        Set<Long> startedCourses = lessons.stream().filter(ProgressServiceImpl::isStarted)
                .map(UserLessonProgressDTO::getIdCourse).collect(Collectors.toSet());
        Optional<UserLessonProgressDTO> nextInStarted = lessons.stream()
                .filter(l -> startedCourses.contains(l.getIdCourse()) && !Boolean.TRUE.equals(l.getFinalized()))
                .findFirst();
        if (nextInStarted.isPresent()) {
            return toResume(nextInStarted.get(), true);
        }
        return lessons.stream().filter(l -> !Boolean.TRUE.equals(l.getFinalized())).findFirst()
                .map(l -> toResume(l, false)).orElse(null);
    }

    private static ProgressSummaryModel.ResumeClass toResume(UserLessonProgressDTO l, boolean resume) {
        return ProgressSummaryModel.ResumeClass.builder()
                .idClass(l.getIdClass())
                .idCourse(l.getIdCourse())
                .idModule(l.getIdModule())
                .title(l.getTitle())
                .courseTitle(l.getCourseTitle())
                .urlImage(l.getUrlImage())
                .progressPercent(lessonPercent(l))
                .lastPositionSeconds(zero(l.getLastPositionSeconds()))
                .duration(l.getDuration())
                .lastWatchedAt(l.getLastWatchedAt())
                .resume(resume)
                .build();
    }

    // ------------------------------------------------------------------ helpers

    private static boolean isStarted(UserClassDTO dto) {
        return Boolean.TRUE.equals(dto.getBegin()) || Boolean.TRUE.equals(dto.getProgress())
                || Boolean.TRUE.equals(dto.getFinalized()) || zero(dto.getAdvance()).signum() > 0;
    }

    private static boolean isStarted(UserLessonProgressDTO dto) {
        return Boolean.TRUE.equals(dto.getBegin()) || Boolean.TRUE.equals(dto.getProgress())
                || Boolean.TRUE.equals(dto.getFinalized()) || zero(dto.getAdvance()).signum() > 0;
    }

    private static BigDecimal lessonPercent(UserClassDTO dto) {
        return Boolean.TRUE.equals(dto.getFinalized()) ? HUNDRED : zero(dto.getAdvance()).min(HUNDRED);
    }

    private static BigDecimal lessonPercent(UserLessonProgressDTO dto) {
        return Boolean.TRUE.equals(dto.getFinalized()) ? HUNDRED : zero(dto.getAdvance()).min(HUNDRED);
    }

    private static BigDecimal average(List<BigDecimal> values) {
        if (values.isEmpty()) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        return values.stream().reduce(BigDecimal.ZERO, BigDecimal::add)
                .divide(BigDecimal.valueOf(values.size()), 2, RoundingMode.HALF_UP);
    }

    private static BigDecimal zero(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    private static double positive(BigDecimal value) {
        if (value == null) {
            return 0;
        }
        double v = value.doubleValue();
        return Double.isFinite(v) && v > 0 ? v : 0;
    }
}
