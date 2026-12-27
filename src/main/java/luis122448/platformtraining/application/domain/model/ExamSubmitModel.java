package luis122448.platformtraining.application.domain.model;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ExamSubmitModel {
    // ISO-8601, with or without offset (e.g. 2026-12-26T10:00:00Z), optional
    private String startAt;
    private List<ExamAnswerModel> answers;
}
