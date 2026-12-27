package luis122448.platformtraining.application.domain.model;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ExamResultModel {
    private Long idQuestion;
    private String question;
    private Integer idAnswer;
    private String answer;
    private Integer idCorrectAnswer;
    private String correctAnswer;
    private Boolean correct;
}
