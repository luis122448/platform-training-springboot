package luis122448.platformtraining.application.persistence.mapper;

import luis122448.platformtraining.application.domain.model.AlternativeModel;
import luis122448.platformtraining.application.domain.model.QuestionModel;
import luis122448.platformtraining.application.persistence.entity.QuestionEntity;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Mappings;

import java.util.ArrayList;
import java.util.List;

@Mapper(componentModel = "spring")
public interface QuestionMapper {

    @Mappings({
            @Mapping(target = "alternatives", expression = "java(toAlternatives(questionEntity))")
    })
    QuestionModel toQuestionModel(QuestionEntity questionEntity);
    List<QuestionModel> toQuestionModelList(List<QuestionEntity> questionEntityList);

    default List<AlternativeModel> toAlternatives(QuestionEntity questionEntity) {
        List<AlternativeModel> alternatives = new ArrayList<>();
        String[] texts = {questionEntity.getAlternative1(), questionEntity.getAlternative2(), questionEntity.getAlternative3(),
                questionEntity.getAlternative4(), questionEntity.getAlternative5()};
        for (int i = 0; i < texts.length; i++) {
            if (texts[i] != null && !texts[i].isBlank()) {
                alternatives.add(new AlternativeModel(i + 1, texts[i]));
            }
        }
        return alternatives;
    }

    default String alternativeText(QuestionEntity questionEntity, Integer idAnswer) {
        if (idAnswer == null) {
            return null;
        }
        return switch (idAnswer) {
            case 1 -> questionEntity.getAlternative1();
            case 2 -> questionEntity.getAlternative2();
            case 3 -> questionEntity.getAlternative3();
            case 4 -> questionEntity.getAlternative4();
            case 5 -> questionEntity.getAlternative5();
            default -> null;
        };
    }
}
