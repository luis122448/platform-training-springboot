package luis122448.platformtraining.application.domain.model;

import lombok.*;

import java.math.BigDecimal;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserModuleModel {

    private Long idCompany;
    private Long idUser;
    private Long idModule;
    private String title;
    private String description;
    private String markdownContent;
    private String urlIcon;
    private String urlLogo;
    private String urlBackground;
    private Boolean locked;
    private Boolean begin;
    private Boolean progress;
    private Boolean finalized;
    private BigDecimal advance;
    private BigDecimal requiredTime;
    private List<UserCourseModel> userCourseModelList;
}
