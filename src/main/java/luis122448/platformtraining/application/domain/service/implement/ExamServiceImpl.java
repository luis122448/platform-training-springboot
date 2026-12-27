package luis122448.platformtraining.application.domain.service.implement;

import luis122448.platformtraining.application.domain.model.*;
import luis122448.platformtraining.application.domain.service.service.ExamService;
import luis122448.platformtraining.application.persistence.entity.CourseEntity;
import luis122448.platformtraining.application.persistence.entity.ExamEntity;
import luis122448.platformtraining.application.persistence.entity.QuestionEntity;
import luis122448.platformtraining.application.persistence.entity.UserExamEntity;
import luis122448.platformtraining.application.persistence.entity.key.CourseKey;
import luis122448.platformtraining.application.persistence.entity.key.ExamKey;
import luis122448.platformtraining.application.persistence.mapper.ExamMapper;
import luis122448.platformtraining.application.persistence.mapper.QuestionMapper;
import luis122448.platformtraining.application.persistence.mapper.UserExamMapper;
import luis122448.platformtraining.application.persistence.repository.CourseRepository;
import luis122448.platformtraining.application.persistence.repository.ExamRepository;
import luis122448.platformtraining.application.persistence.repository.QuestionRepository;
import luis122448.platformtraining.application.persistence.repository.UserExamRepository;
import luis122448.platformtraining.security.application.domain.componnet.SecurityContextInitializer;
import luis122448.platformtraining.util.exception.GenericListServiceException;
import luis122448.platformtraining.util.exception.GenericObjectServiceException;
import luis122448.platformtraining.util.object.api.ApiResponseList;
import luis122448.platformtraining.util.object.api.ApiResponseObject;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import static luis122448.platformtraining.application.domain.constant.ErrorMessages.*;

import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.*;

@Service
public class ExamServiceImpl implements ExamService {

    public static final String MAX_ATTEMPTS_REACHED = "Has alcanzado el número máximo de intentos";
    public static final String ALREADY_APPROVED = "Ya aprobaste este examen";

    private final SecurityContextInitializer securityContextInitializer;
    private final ExamRepository examRepository;
    private final CourseRepository courseRepository;
    private final QuestionRepository questionRepository;
    private final UserExamRepository userExamRepository;
    private final ExamMapper examMapper;
    private final QuestionMapper questionMapper;
    private final UserExamMapper userExamMapper;

    public ExamServiceImpl(SecurityContextInitializer securityContextInitializer, ExamRepository examRepository, CourseRepository courseRepository, QuestionRepository questionRepository, UserExamRepository userExamRepository, ExamMapper examMapper, QuestionMapper questionMapper, UserExamMapper userExamMapper) {
        this.securityContextInitializer = securityContextInitializer;
        this.examRepository = examRepository;
        this.courseRepository = courseRepository;
        this.questionRepository = questionRepository;
        this.userExamRepository = userExamRepository;
        this.examMapper = examMapper;
        this.questionMapper = questionMapper;
        this.userExamMapper = userExamMapper;
    }

    @Override
    public ApiResponseObject<ExamModel> findByCourse(Long idCourse) throws GenericObjectServiceException {
        Long idCompany = securityContextInitializer.getIdCompany();
        CourseEntity courseEntity = this.courseRepository.findById(new CourseKey(idCompany, idCourse)).orElseThrow(
                () -> new GenericObjectServiceException(COURSE_NOT_FOUND_MESSAGE, "COURSE [" + idCourse + "] NOT EXISTS")
        );
        ExamModel examModel = this.examMapper.toExamModel(findActiveExam(idCompany, courseEntity.getIdExam()));
        examModel.setCourseTitle(courseEntity.getTitle());
        examModel.setCourseUrlIcon(courseEntity.getUrlIcon());
        return new ApiResponseObject<>(Optional.of(examModel));
    }

    @Override
    public ApiResponseObject<ExamModel> findByExam(Long idExam) throws GenericObjectServiceException {
        Long idCompany = securityContextInitializer.getIdCompany();
        ExamEntity examEntity = findActiveExam(idCompany, idExam);
        ExamModel examModel = this.examMapper.toExamModel(examEntity);
        this.courseRepository.findById(new CourseKey(idCompany, examEntity.getIdCourse())).ifPresent(courseEntity -> {
            examModel.setCourseTitle(courseEntity.getTitle());
            examModel.setCourseUrlIcon(courseEntity.getUrlIcon());
        });
        return new ApiResponseObject<>(Optional.of(examModel));
    }

    @Override
    public ApiResponseList<QuestionModel> findQuestions(Long idExam) throws GenericListServiceException {
        Long idCompany = securityContextInitializer.getIdCompany();
        List<QuestionModel> questions = this.questionMapper.toQuestionModelList(this.questionRepository.findByIdExam(idCompany, idExam));
        return new ApiResponseList<>(Optional.of(questions));
    }

    @Override
    @Transactional
    public ApiResponseObject<UserExamModel> submit(Long idExam, ExamSubmitModel examSubmitModel) throws GenericObjectServiceException {
        Long idCompany = securityContextInitializer.getIdCompany();
        Long idUser = securityContextInitializer.getIdUser();
        ExamEntity examEntity = findActiveExam(idCompany, idExam);

        // An approved exam is final: no more attempts
        if (this.userExamRepository.existsApproved(idCompany, idUser, idExam)) {
            return new ApiResponseObject<>(-1, ALREADY_APPROVED, Optional.empty());
        }
        int lastAttempt = this.userExamRepository.findLastAttempt(idCompany, idUser, idExam);
        if (lastAttempt >= examEntity.getMaxAttempts()) {
            return new ApiResponseObject<>(-1, MAX_ATTEMPTS_REACHED, Optional.empty());
        }

        List<QuestionEntity> questions = this.questionRepository.findByIdExam(idCompany, idExam);
        if (questions.isEmpty()) {
            throw new GenericObjectServiceException("El examen no tiene preguntas registradas");
        }

        // First answer per question wins; unknown questions are ignored
        Map<Long, Integer> answers = new HashMap<>();
        if (examSubmitModel != null && examSubmitModel.getAnswers() != null) {
            for (ExamAnswerModel answer : examSubmitModel.getAnswers()) {
                if (answer != null && answer.getIdQuestion() != null) {
                    answers.putIfAbsent(answer.getIdQuestion(), answer.getIdAnswer());
                }
            }
        }

        int score = 0;
        int maxScore = 0;
        int correctAnswers = 0;
        List<ExamResultModel> results = new ArrayList<>();
        for (QuestionEntity question : questions) {
            int questionScore = question.getScore() == null ? 0 : question.getScore();
            Integer chosen = answers.get(question.getIdQuestion());
            boolean correct = chosen != null && chosen.equals(question.getIdAnswer());
            maxScore += questionScore;
            if (correct) {
                score += questionScore;
                correctAnswers++;
            }
            results.add(ExamResultModel.builder()
                    .idQuestion(question.getIdQuestion())
                    .question(question.getQuestion())
                    .idAnswer(chosen)
                    .answer(this.questionMapper.alternativeText(question, chosen))
                    .idCorrectAnswer(question.getIdAnswer())
                    .correctAnswer(this.questionMapper.alternativeText(question, question.getIdAnswer()))
                    .correct(correct)
                    .build());
        }

        LocalDateTime finishAt = LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS);
        LocalDateTime startAt = parseStartAt(examSubmitModel == null ? null : examSubmitModel.getStartAt(), finishAt);

        UserExamEntity userExamEntity = UserExamEntity.builder()
                .idCompany(idCompany)
                .idUser(idUser)
                .idExam(idExam)
                .attempt(lastAttempt + 1)
                .score(score)
                .maxScore(maxScore)
                .correctAnswers(correctAnswers)
                .totalQuestions(questions.size())
                .approved(score >= examEntity.getMinScore())
                .startAt(startAt)
                .finishAt(finishAt)
                .build();
        this.userExamRepository.save(userExamEntity);

        UserExamModel userExamModel = toModel(userExamEntity, examEntity);
        userExamModel.setResults(results);
        return new ApiResponseObject<>(Optional.of(userExamModel));
    }

    @Override
    public ApiResponseList<UserExamModel> findAttempts(Long idExam) throws GenericListServiceException {
        Long idCompany = securityContextInitializer.getIdCompany();
        Long idUser = securityContextInitializer.getIdUser();
        ExamEntity examEntity = this.examRepository.findById(new ExamKey(idCompany, idExam))
                .orElseThrow(() -> new GenericListServiceException(EXAM_NOT_FOUND_MESSAGE, "EXAM [" + idExam + "] NOT EXISTS"));
        List<UserExamModel> attempts = this.userExamRepository.findByUserAndExam(idCompany, idUser, idExam).stream()
                .map(entity -> toModel(entity, examEntity))
                .toList();
        return new ApiResponseList<>(Optional.of(attempts));
    }

    private ExamEntity findActiveExam(Long idCompany, Long idExam) throws GenericObjectServiceException {
        return this.examRepository.findById(new ExamKey(idCompany, idExam))
                .filter(exam -> "Y".equals(exam.getStatus()))
                .orElseThrow(() -> new GenericObjectServiceException(EXAM_NOT_FOUND_MESSAGE, "EXAM [" + idExam + "] NOT EXISTS"));
    }

    private UserExamModel toModel(UserExamEntity entity, ExamEntity examEntity) {
        UserExamModel model = this.userExamMapper.toUserExamModel(entity);
        model.setMinScore(examEntity.getMinScore());
        model.setMaxAttempts(examEntity.getMaxAttempts());
        model.setIdCourse(examEntity.getIdCourse());
        return model;
    }

    // Accepts ISO dates with offset (2026-12-26T15:00:00Z) or local (2026-12-26T10:00:00); falls back to finishAt
    private static LocalDateTime parseStartAt(String value, LocalDateTime finishAt) {
        if (!StringUtils.hasText(value)) {
            return finishAt;
        }
        LocalDateTime parsed;
        try {
            parsed = OffsetDateTime.parse(value).atZoneSameInstant(ZoneId.systemDefault()).toLocalDateTime();
        } catch (DateTimeParseException e) {
            try {
                parsed = LocalDateTime.parse(value);
            } catch (DateTimeParseException ignored) {
                return finishAt;
            }
        }
        parsed = parsed.truncatedTo(ChronoUnit.SECONDS);
        return parsed.isAfter(finishAt) ? finishAt : parsed;
    }
}
