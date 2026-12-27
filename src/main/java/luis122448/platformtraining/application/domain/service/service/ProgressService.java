package luis122448.platformtraining.application.domain.service.service;

import luis122448.platformtraining.application.domain.model.ClassProgressModel;
import luis122448.platformtraining.application.domain.model.ProgressSummaryModel;
import luis122448.platformtraining.application.domain.model.UserClassModel;
import luis122448.platformtraining.util.exception.GenericObjectServiceException;
import luis122448.platformtraining.util.object.api.ApiResponseObject;

public interface ProgressService {
    ApiResponseObject<UserClassModel> saveProgress(ClassProgressModel request) throws GenericObjectServiceException;
    void refreshCourse(Long idCompany, Long idUser, Long idCourse);
    ApiResponseObject<ProgressSummaryModel> summary();
}
