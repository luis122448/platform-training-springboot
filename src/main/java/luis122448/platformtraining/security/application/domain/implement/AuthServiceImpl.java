package luis122448.platformtraining.security.application.domain.implement;

import io.jsonwebtoken.JwtException;
import luis122448.platformtraining.components.RegisterUserInit;
import luis122448.platformtraining.security.application.domain.model.*;
import luis122448.platformtraining.security.application.domain.service.AuthService;
import luis122448.platformtraining.security.application.domain.service.VerifyCodeService;
import luis122448.platformtraining.security.authentication.component.JWTUtils;
import luis122448.platformtraining.security.authentication.component.MetadataService;
import luis122448.platformtraining.security.authentication.user.UserDetailsCustom;
import luis122448.platformtraining.security.authentication.user.UserDetailsServiceCustom;
import luis122448.platformtraining.util.exception.GenericAuthServiceException;
import luis122448.platformtraining.util.object.api.ApiResponseMetadata;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.Map;
import java.util.Optional;

import static luis122448.platformtraining.security.authentication.constant.AUTHConstant.*;

@Service
public class AuthServiceImpl implements AuthService {
	private final UserDetailsServiceCustom userDetailsServiceCustom;
	private final BCryptPasswordEncoder bCryptPasswordEncoder;
	private final MetadataService metadataService;
	private final VerifyCodeService verifyCodeService;
	private final JWTUtils jwtUtils;
	private final RegisterUserInit registerUserInit;
	public AuthServiceImpl(UserDetailsServiceCustom userDetailsServiceCustom, BCryptPasswordEncoder bCryptPasswordEncoder, MetadataService metadataService, VerifyCodeService verifyCodeService, JWTUtils jwtUtils, RegisterUserInit registerUserInit) {
		this.userDetailsServiceCustom = userDetailsServiceCustom;
		this.bCryptPasswordEncoder = bCryptPasswordEncoder;
		this.metadataService = metadataService;
		this.verifyCodeService = verifyCodeService;
		this.jwtUtils = jwtUtils;
		this.registerUserInit = registerUserInit;
	}

	@Override
	public ApiResponseMetadata<?,?> login(LoginModel loginModel) throws GenericAuthServiceException {
		if (loginModel == null || !StringUtils.hasText(loginModel.getUsername()) || !StringUtils.hasText(loginModel.getPassword())) {
			throw new GenericAuthServiceException(INVALID_CREDENTIALS, "MISSING CREDENTIALS");
		}
		UserDetailsCustom userDetailsCustom = this.userDetailsServiceCustom.loadUserByUsernameAndCompany(loginModel.getCompany(), loginModel.getUsername());
		if(!bCryptPasswordEncoder.matches(loginModel.getPassword(), userDetailsCustom.getPassword())){
			throw new GenericAuthServiceException(INVALID_CREDENTIALS, "PASSWORD INCORRECT");
		}
		if(userDetailsCustom.getNivel() == null || userDetailsCustom.getNivel() == 0){
			return authenticated(userDetailsCustom);
		}
		Optional<VerifyCodeModel> verifyCodeModel = this.verifyCodeService.createCode(userDetailsCustom.getIdCompany(),userDetailsCustom.getCompany(),userDetailsCustom.getUsername());
		return new ApiResponseMetadata<>(verifyCodeModel,Optional.empty());
	}

	@Override
	public ApiResponseMetadata<?,?> verifyCode(VerifyCodeModel verifyCodeModel) throws GenericAuthServiceException {
		this.verifyCodeService.verifyCode(verifyCodeModel.getCompany(), verifyCodeModel.getUsername(), verifyCodeModel.getVerifyCode());
		UserDetailsCustom userDetailsCustom = this.userDetailsServiceCustom.loadUserByUsernameAndCompany(verifyCodeModel.getCompany(), verifyCodeModel.getUsername());
		return authenticated(userDetailsCustom);
	}

	@Override
	public ApiResponseMetadata<?,?> refreshToken(RefreshTokenModel refreshTokenModel) throws GenericAuthServiceException {
		String refreshToken = refreshTokenModel == null ? null : refreshTokenModel.getRefreshToken();
		if (!StringUtils.hasText(refreshToken)) {
			throw new GenericAuthServiceException(INVALID_TOKEN, "REFRESH TOKEN IS REQUIRED");
		}
		Map<String, Object> tokenData;
		try {
			tokenData = this.jwtUtils.getDataJwtToken(refreshToken);
		} catch (JwtException | IllegalArgumentException e) {
			throw new GenericAuthServiceException(INVALID_TOKEN, "INVALID REFRESH TOKEN: " + e.getMessage());
		}
		if (TOKEN_TYPE_ACCESS.equals(tokenData.get(TOKEN_TYPE))) {
			throw new GenericAuthServiceException(INVALID_TOKEN, "ACCESS TOKEN USED AS REFRESH TOKEN");
		}
		UserDetailsCustom userDetailsCustom;
		try {
			userDetailsCustom = this.userDetailsServiceCustom.loadUserByUsernameAndCompany(String.valueOf(tokenData.get(COMPANY)), String.valueOf(tokenData.get(USERNAME)));
		} catch (UsernameNotFoundException e) {
			throw new GenericAuthServiceException(INVALID_TOKEN, "USER NOT FOUND");
		}
		return new ApiResponseMetadata<>(this.createToken(userDetailsCustom), Optional.empty());
	}

	private ApiResponseMetadata<?,?> authenticated(UserDetailsCustom userDetailsCustom) throws GenericAuthServiceException {
		// Make sure the user has progress rows for every course before building the metadata
		this.registerUserInit.registerUserProgress(userDetailsCustom.getIdCompany(), userDetailsCustom.getIdUser());
		Optional<TokenModel> tokenModel = this.createToken(userDetailsCustom);
		Optional<MetadataModel> metadataModel = this.metadataService.initMetadata(userDetailsCustom.getIdCompany(), userDetailsCustom.getIdUser());
		return new ApiResponseMetadata<>(tokenModel, metadataModel);
	}

	private Optional<TokenModel> createToken(UserDetailsCustom userDetailsCustom) {
		String token = this.jwtUtils.generateJwtToken(userDetailsCustom, false);
		String refreshToken = this.jwtUtils.generateJwtToken(userDetailsCustom, true);
		return Optional.of(new TokenModel(userDetailsCustom.getUsername(), userDetailsCustom.getRole(), token, refreshToken));
	}

}
