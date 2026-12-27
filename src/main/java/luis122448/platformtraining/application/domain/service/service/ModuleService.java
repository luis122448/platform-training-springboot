package luis122448.platformtraining.application.domain.service.service;

import luis122448.platformtraining.application.domain.model.ModuleModel;
import luis122448.platformtraining.application.domain.model.UserModuleModel;
import luis122448.platformtraining.util.exception.GenericListServiceException;
import luis122448.platformtraining.util.exception.GenericObjectServiceException;
import luis122448.platformtraining.util.object.api.ApiResponseList;
import luis122448.platformtraining.util.object.api.ApiResponseObject;

import java.util.List;

public interface ModuleService {
    ApiResponseList<ModuleModel> findByUser() throws GenericListServiceException;
    List<ModuleModel> findByUser(Long idCompany, Long idUser);
    ApiResponseObject<UserModuleModel> findByModule(Long idModule) throws GenericObjectServiceException, GenericListServiceException;
}
