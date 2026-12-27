package luis122448.platformtraining.application.web.controller;

import luis122448.platformtraining.application.domain.model.CompanyProfileModel;
import luis122448.platformtraining.application.persistence.repository.CompanyProfileRepository;
import luis122448.platformtraining.security.application.domain.componnet.SecurityContextInitializer;
import luis122448.platformtraining.util.object.api.ApiResponseObject;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Optional;

import static luis122448.platformtraining.application.web.constant.APIConstant.API_COMPANY;

@RestController
@RequestMapping(API_COMPANY)
public class CompanyController {
    private final CompanyProfileRepository companyProfileRepository;
    private final SecurityContextInitializer securityContextInitializer;

    public CompanyController(CompanyProfileRepository companyProfileRepository, SecurityContextInitializer securityContextInitializer) {
        this.companyProfileRepository = companyProfileRepository;
        this.securityContextInitializer = securityContextInitializer;
    }

    // Profile of the signed-in user's company; status 0 when it has none yet
    @GetMapping("/profile")
    public ResponseEntity<ApiResponseObject<CompanyProfileModel>> profile() {
        Optional<CompanyProfileModel> profile = this.companyProfileRepository
                .findById(this.securityContextInitializer.getIdCompany())
                .filter(p -> !"N".equals(p.getStatus()))
                .map(CompanyProfileModel::of);
        if (profile.isEmpty()) {
            return ResponseEntity.ok(new ApiResponseObject<>(0, "Company profile not found", Optional.empty()));
        }
        return ResponseEntity.ok(new ApiResponseObject<>(profile));
    }
}
