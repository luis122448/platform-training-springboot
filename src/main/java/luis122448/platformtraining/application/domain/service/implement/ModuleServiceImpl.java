package luis122448.platformtraining.application.domain.service.implement;

import luis122448.platformtraining.application.domain.model.ModuleModel;
import luis122448.platformtraining.application.domain.model.UserCourseModel;
import luis122448.platformtraining.application.domain.model.UserModuleModel;
import luis122448.platformtraining.application.domain.service.service.ModuleService;
import luis122448.platformtraining.application.domain.service.service.UserCourseService;
import luis122448.platformtraining.application.persistence.entity.ModuleEntity;
import luis122448.platformtraining.application.persistence.entity.key.ModuleKey;
import luis122448.platformtraining.application.persistence.mapper.ModuleMapper;
import luis122448.platformtraining.application.persistence.repository.ModuleRepository;
import luis122448.platformtraining.security.application.domain.componnet.SecurityContextInitializer;
import luis122448.platformtraining.util.exception.GenericListServiceException;
import luis122448.platformtraining.util.exception.GenericObjectServiceException;
import luis122448.platformtraining.util.object.api.ApiResponseList;
import luis122448.platformtraining.util.object.api.ApiResponseObject;
import org.springframework.stereotype.Service;

import static luis122448.platformtraining.application.domain.constant.ErrorMessages.*;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

@Service
public class ModuleServiceImpl implements ModuleService {
    private final ModuleRepository moduleRepository;
    private final ModuleMapper moduleMapper;
    private final UserCourseService userCourseService;
    private final SecurityContextInitializer securityContextInitializer;
    public ModuleServiceImpl(ModuleRepository moduleRepository, ModuleMapper moduleMapper, UserCourseService userCourseService, SecurityContextInitializer securityContextInitializer) {
        this.moduleRepository = moduleRepository;
        this.moduleMapper = moduleMapper;
        this.userCourseService = userCourseService;
        this.securityContextInitializer = securityContextInitializer;
    }
    @Override
    public ApiResponseList<ModuleModel> findByUser() throws GenericListServiceException {
        List<ModuleModel> list = findByUser(securityContextInitializer.getIdCompany(), securityContextInitializer.getIdUser());
        if(list.isEmpty()) {
            throw new GenericListServiceException(404);
        }
        return new ApiResponseList<>(Optional.of(list));
    }

    @Override
    public List<ModuleModel> findByUser(Long idCompany, Long idUser) {
        return this.moduleMapper.toModuleModelList(this.moduleRepository.findByIdUser(idCompany, idUser));
    }

    @Override
    public ApiResponseObject<UserModuleModel> findByModule(Long idModule) throws GenericObjectServiceException, GenericListServiceException {
        Long idCompany = securityContextInitializer.getIdCompany();
        Long idUser = securityContextInitializer.getIdUser();
        ModuleEntity moduleEntity = this.moduleRepository.findById(new ModuleKey(idCompany, idModule))
                .filter(module -> "Y".equals(module.getStatus()))
                .orElseThrow(() -> new GenericObjectServiceException(MODULE_NOT_FOUND_MESSAGE, "MODULE [" + idModule + "] NOT EXISTS"));
        List<UserCourseModel> courses = this.userCourseService.findByModule(idModule).getList().orElse(new ArrayList<>());

        // Module progress is derived from the user's course progress
        BigDecimal advance = courses.isEmpty() ? BigDecimal.ZERO : courses.stream()
                .map(UserCourseModel::getAdvance).filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .divide(BigDecimal.valueOf(courses.size()), 2, RoundingMode.HALF_UP);
        BigDecimal requiredTime = courses.stream()
                .map(UserCourseModel::getRequiredTime).filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        UserModuleModel userModuleModel = UserModuleModel.builder()
                .idCompany(idCompany)
                .idUser(idUser)
                .idModule(moduleEntity.getIdModule())
                .title(moduleEntity.getTitle())
                .description(moduleEntity.getDescription())
                .markdownContent(moduleEntity.getMarkdownContent())
                .urlIcon(moduleEntity.getUrlIcon())
                .urlLogo(moduleEntity.getUrlLogo())
                .urlBackground(moduleEntity.getUrlBackground())
                .locked(false)
                .begin(courses.stream().anyMatch(c -> Boolean.TRUE.equals(c.getBegin())))
                .progress(courses.stream().anyMatch(c -> Boolean.TRUE.equals(c.getProgress())))
                .finalized(!courses.isEmpty() && courses.stream().allMatch(c -> Boolean.TRUE.equals(c.getFinalized())))
                .advance(advance)
                .requiredTime(requiredTime)
                .userCourseModelList(courses)
                .build();
        return new ApiResponseObject<>(Optional.of(userModuleModel));
    }
}
