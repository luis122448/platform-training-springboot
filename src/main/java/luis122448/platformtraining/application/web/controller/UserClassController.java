package luis122448.platformtraining.application.web.controller;

import io.swagger.v3.oas.annotations.Operation;
import luis122448.platformtraining.application.domain.model.ClassProgressModel;
import luis122448.platformtraining.application.domain.model.GenerateByCourseModel;
import luis122448.platformtraining.application.domain.model.UserClassModel;
import luis122448.platformtraining.application.domain.service.service.ProgressService;
import luis122448.platformtraining.application.domain.service.service.UserClassService;
import luis122448.platformtraining.security.application.domain.componnet.SecurityContextInitializer;
import luis122448.platformtraining.util.exception.GenericListServiceException;
import luis122448.platformtraining.util.exception.GenericObjectServiceException;
import luis122448.platformtraining.util.object.api.ApiResponseList;
import luis122448.platformtraining.util.object.api.ApiResponseObject;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import static luis122448.platformtraining.application.web.constant.APIConstant.*;

@RestController
@RequestMapping(API_USER_CLASS)
public class UserClassController {

    private final UserClassService userClassService;
    private final ProgressService progressService;
    private final SecurityContextInitializer securityContextInitializer;

    public UserClassController(UserClassService userClassService, ProgressService progressService, SecurityContextInitializer securityContextInitializer) {
        this.userClassService = userClassService;
        this.progressService = progressService;
        this.securityContextInitializer = securityContextInitializer;
    }

    @Operation(tags = {TAG_USER_APP})
    @GetMapping("/by-class")
    public ResponseEntity<?> findByIdClass(@RequestParam(value = "idClass") Long idClass) throws GenericObjectServiceException, GenericListServiceException{
        ApiResponseObject<UserClassModel> responseObject =  this.userClassService.findByClass(idClass);
        return ResponseEntity.ok(responseObject);
    }

    @Operation(tags = {TAG_USER_APP})
    @GetMapping("/by-course")
    public ResponseEntity<?> findByIdCourse(@RequestParam(value = "idCourse") Long idCourse) throws GenericListServiceException{
        ApiResponseList<UserClassModel> responseObject =  this.userClassService.findByCourse(idCourse);
        return ResponseEntity.ok(responseObject);
    }

    // Accepts query params (/by-course?idCourse=&idUser=) or a JSON body {idCourse, idUser} (/generate-by-course)
    @Operation(tags = {TAG_ADMINISTRATOR_APP})
    @PostMapping({"/by-course", "/generate-by-course"})
    public ResponseEntity<?> generateByCourse(@RequestParam(value = "idCourse", required = false) Long idCourse,
                                              @RequestParam(value = "idUser", required = false) Long idUser,
                                              @RequestBody(required = false) GenerateByCourseModel body) throws GenericListServiceException {
        Long course = idCourse != null ? idCourse : (body != null ? body.getIdCourse() : null);
        Long user = idUser != null ? idUser : (body != null ? body.getIdUser() : null);
        if (course == null) {
            throw new GenericListServiceException(-1, "idCourse es obligatorio");
        }
        if (user == null) {
            user = this.securityContextInitializer.getIdUser();
        }
        ApiResponseList<UserClassModel> responseObject = this.userClassService.generateByCourse(course, user);
        return ResponseEntity.ok(responseObject);
    }

    @Operation(tags = {TAG_USER_APP})
    @PutMapping()
    public ResponseEntity<?> update(@RequestParam(value = "idClass", required = false) Long idClass,
                                    @RequestBody UserClassModel userClassModel) throws GenericObjectServiceException {
        ApiResponseObject<UserClassModel> responseObject = this.userClassService.update(idClass, userClassModel);
        return ResponseEntity.ok(responseObject);
    }


    // Player heartbeat: {idClass, currentTime, duration, watchedRanges}. Idempotent; percent and completion
    // are computed here from the merged ranges (see ProgressServiceImpl)
    @Operation(tags = {TAG_USER_APP})
    @RequestMapping(value = "/progress", method = {RequestMethod.POST, RequestMethod.PUT})
    public ResponseEntity<?> saveProgress(@RequestBody ClassProgressModel body) throws GenericObjectServiceException {
        return ResponseEntity.ok(this.progressService.saveProgress(body));
    }

}
