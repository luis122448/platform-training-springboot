package luis122448.platformtraining.application.persistence.mapper;

import luis122448.platformtraining.application.domain.model.UserExamModel;
import luis122448.platformtraining.application.persistence.entity.UserExamEntity;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Mappings;

import java.util.List;

@Mapper(componentModel = "spring")
public interface UserExamMapper {

    @Mappings({
            @Mapping(target = "idCourse", ignore = true),
            @Mapping(target = "minScore", ignore = true),
            @Mapping(target = "maxAttempts", ignore = true),
            @Mapping(target = "results", ignore = true)
    })
    UserExamModel toUserExamModel(UserExamEntity userExamEntity);
    List<UserExamModel> toUserExamModelList(List<UserExamEntity> userExamEntityList);
}
