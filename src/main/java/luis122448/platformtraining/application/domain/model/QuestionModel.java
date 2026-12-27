package luis122448.platformtraining.application.domain.model;

import lombok.*;
import luis122448.platformtraining.application.persistence.entity.enums.TypeQuestionEnum;

import java.math.BigDecimal;
import java.util.List;

// Exam question as shown to the student: the correct answer is never included
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class QuestionModel {
    private Long idExam;
    private Long idQuestion;
    private TypeQuestionEnum typeQuestion;
    private BigDecimal position;
    private String question;
    private List<AlternativeModel> alternatives;
    private Integer score;
}
