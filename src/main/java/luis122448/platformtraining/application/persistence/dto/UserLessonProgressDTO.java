package luis122448.platformtraining.application.persistence.dto;

import lombok.*;
import luis122448.platformtraining.application.persistence.entity.enums.TypeClassEnum;

import java.math.BigDecimal;
import java.time.LocalDateTime;

// One lesson row of the user's progress (home summary)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class UserLessonProgressDTO {

    private Long idModule;
    private Long idCourse;
    private String courseTitle;
    private Long idClass;
    private TypeClassEnum typeClass;
    private BigDecimal position;
    private String title;
    private String urlImage;
    private Integer duration;
    private Boolean begin;
    private Boolean progress;
    private Boolean finalized;
    private BigDecimal advance;
    private BigDecimal lastPositionSeconds;
    private LocalDateTime lastWatchedAt;

}
