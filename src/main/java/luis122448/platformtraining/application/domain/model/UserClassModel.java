package luis122448.platformtraining.application.domain.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.*;
import luis122448.platformtraining.application.persistence.entity.enums.TypeClassEnum;

import java.math.BigDecimal;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserClassModel {

    private Long idCompany;
    private Long idUser;
    private Long idClass;
    private Long idCourse;
    private TypeClassEnum typeClass;
    private BigDecimal position;
    private String title;
    private String description;
    private String markdownContent;
    private String urlImage;
    private String idVideo;
    private String urlVideo;
    private Integer duration;
    private Boolean locked;
    private Boolean begin;
    private Boolean progress;
    private Boolean finalized;
    private BigDecimal advance;
    private BigDecimal requiredTime;
    private List<CommentModel> commentModelList;
    private TeacherModel teacherModel;
    // View flags sent by the video player, write-only
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private Boolean isShow;
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private Boolean isComplete;
}
