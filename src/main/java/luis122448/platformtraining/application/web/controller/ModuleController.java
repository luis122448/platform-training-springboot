package luis122448.platformtraining.application.web.controller;

import luis122448.platformtraining.application.domain.service.service.ModuleService;
import luis122448.platformtraining.application.domain.service.service.ProgressService;
import luis122448.platformtraining.util.exception.GenericListServiceException;
import luis122448.platformtraining.util.exception.GenericObjectServiceException;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import static luis122448.platformtraining.application.web.constant.APIConstant.API_MODULE;

@RestController
@RequestMapping(API_MODULE)
public class ModuleController {
    private final ModuleService moduleService;
    private final ProgressService progressService;
    public ModuleController(ModuleService moduleService, ProgressService progressService) {
        this.moduleService = moduleService;
        this.progressService = progressService;
    }
    // Home: overall / per-module progress and the class to resume, in one call
    @GetMapping("/progress")
    public ResponseEntity<?> progress() {
        return ResponseEntity.ok(this.progressService.summary());
    }
    @GetMapping("/by-user")
    public ResponseEntity<?> findByUser() throws GenericListServiceException {
        return ResponseEntity.ok(this.moduleService.findByUser());
    }
    @GetMapping("/by-module")
    public ResponseEntity<?> findByModule(@RequestParam(name = "idModule") Long idModule) throws GenericObjectServiceException, GenericListServiceException {
        return ResponseEntity.ok(this.moduleService.findByModule(idModule));
    }
}
