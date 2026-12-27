package luis122448.platformtraining.application.domain.model;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ExamAnswerModel {
    private Long idQuestion;
    private Integer idAnswer;
}
