package luis122448.platformtraining.security.authentication.component;

import luis122448.platformtraining.application.domain.service.service.ModuleService;
import luis122448.platformtraining.security.application.domain.model.MetadataModel;
import luis122448.platformtraining.security.application.domain.service.UserService;
import luis122448.platformtraining.util.exception.GenericAuthServiceException;
import luis122448.platformtraining.util.exception.GenericObjectServiceException;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class MetadataService {
    private final UserService userService;
    private final ModuleService moduleService;
    public MetadataService(ModuleService moduleService, UserService userService) {
        this.userService = userService;
        this.moduleService = moduleService;
    }

    // At login there is no security context yet, so the authenticated user is passed explicitly
    public Optional<MetadataModel> initMetadata(Long idCompany, Long idUser) throws GenericAuthServiceException {
        try {
            MetadataModel metadataModel = new MetadataModel();
            metadataModel.setUser(this.userService.findByUser(idCompany, idUser).getObject().orElseThrow(
                    () -> new GenericObjectServiceException("USER NOT FOUND")
            ));
            metadataModel.setModules(this.moduleService.findByUser(idCompany, idUser));
            return Optional.of(metadataModel);
        } catch (GenericObjectServiceException e) {
            throw new GenericAuthServiceException(e.getMessage());
        }
    }
}
