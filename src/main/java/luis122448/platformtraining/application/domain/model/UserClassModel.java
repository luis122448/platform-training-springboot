package luis122448.platformtraining.application.domain.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.*;
import luis122448.platformtraining.application.persistence.entity.enums.TypeClassEnum;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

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
    // YOUTUBE: play idVideo on YouTube; HOSTED: GET /media-api/videos/{idMediaVideo} for the signed hlsUrl
    private String videoSource;
    private UUID idMediaVideo;
    private Boolean locked;
    private Boolean begin;
    private Boolean progress;
    private Boolean finalized;
    private BigDecimal advance;
    private BigDecimal requiredTime;
    // Viewing progress, computed by the backend (POST /users-class/progress)
    private BigDecimal lastPositionSeconds;
    private List<List<Double>> watchedRanges;
    private BigDecimal watchedSeconds;
    private BigDecimal progressPercent;
    private Boolean completed;
    private LocalDateTime completedAt;
    private LocalDateTime lastWatchedAt;
    private List<CommentModel> commentModelList;
    private TeacherModel teacherModel;
    // View flags sent by the video player, write-only
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private Boolean isShow;
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private Boolean isComplete;
}
