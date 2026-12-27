package luis122448.platformtraining.security.application.web.controller;

import luis122448.platformtraining.security.application.domain.model.LoginModel;
import luis122448.platformtraining.security.application.domain.model.RefreshTokenModel;
import luis122448.platformtraining.security.application.domain.model.VerifyCodeModel;
import luis122448.platformtraining.security.application.domain.service.AuthService;
import luis122448.platformtraining.util.exception.GenericAuthServiceException;
import luis122448.platformtraining.util.object.api.ApiResponseMetadata;
import org.springframework.http.ResponseEntity;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import static luis122448.platformtraining.security.authentication.constant.AUTHConstant.*;

@RestController
@RequestMapping(API_AUTH)
public class AuthController {
    private final AuthService authService;
    public AuthController(AuthService authService) {
        this.authService = authService;
    }
    @PostMapping(PATH_LOGIN)
    public ResponseEntity<?> login(@RequestBody LoginModel loginModel) throws GenericAuthServiceException {
        ApiResponseMetadata<?,?> response = this.authService.login(loginModel);
        return ResponseEntity.ok(response);
    }

    @PostMapping(PATH_VERIFY_CODE)
    public ResponseEntity<?> verifyCode(@RequestBody VerifyCodeModel verifyCodeModel) throws GenericAuthServiceException {
        ApiResponseMetadata<?,?> response = this.authService.verifyCode(verifyCodeModel);
        return ResponseEntity.ok(response);
    }

    // Body {refreshToken} (frontend) or header "RefreshToken"; both paths are accepted
    @PostMapping({PATH_REFRESH_TOKEN, PATH_REFRESH_TOKEN_ALIAS})
    public ResponseEntity<?> refreshToken(@RequestBody(required = false) RefreshTokenModel refreshTokenModel,
                                          @RequestHeader(value = HEADER_REFRESH_TOKEN_KEY, required = false) String refreshTokenHeader) {
        RefreshTokenModel request = refreshTokenModel;
        if ((request == null || !StringUtils.hasText(request.getRefreshToken())) && StringUtils.hasText(refreshTokenHeader)) {
            request = new RefreshTokenModel(refreshTokenHeader.startsWith(TOKEN_BEARER_PREFIX)
                    ? refreshTokenHeader.substring(TOKEN_BEARER_PREFIX.length()) : refreshTokenHeader);
        }
        try {
            return ResponseEntity.ok(this.authService.refreshToken(request));
        } catch (GenericAuthServiceException e) {
            // Same contract as login/verify-code: HTTP 200 + negative status
            return ResponseEntity.ok(new ApiResponseMetadata<>(-401, e.getMessage()));
        }
    }

}
