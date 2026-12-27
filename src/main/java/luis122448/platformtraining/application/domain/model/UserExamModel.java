package luis122448.platformtraining.application.domain.model;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.*;

import java.time.LocalDateTime;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserExamModel {
    private Long idExam;
    private Long idCourse;
    private Integer attempt;
    private Integer score;
    private Integer maxScore;
    private Integer minScore;
    private Integer maxAttempts;
    private Integer correctAnswers;
    private Integer totalQuestions;
    private Boolean approved;
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ss")
    private LocalDateTime startAt;
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ss")
    private LocalDateTime finishAt;
    // Only filled right after submitting an attempt
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private List<ExamResultModel> results;
}
