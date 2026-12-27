package luis122448.platformtraining.security.application.domain.implement;

import lombok.extern.slf4j.Slf4j;
import luis122448.platformtraining.security.authentication.component.TOTPUtil;
import luis122448.platformtraining.security.application.domain.model.VerifyCodeModel;
import luis122448.platformtraining.security.application.domain.service.VerifyCodeService;
import luis122448.platformtraining.security.application.persistence.entity.UserEntity;
import luis122448.platformtraining.security.application.persistence.repository.UserRepository;
import luis122448.platformtraining.util.exception.GenericAuthServiceException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.Optional;

import static luis122448.platformtraining.security.authentication.constant.AUTHConstant.INVALID_CREDENTIALS;
import static luis122448.platformtraining.security.authentication.constant.AUTHConstant.INVALID_VERIFY_CODE_MESSAGE;

@Slf4j
@Service
public class VerifyCodeServiceImpl implements VerifyCodeService {
	private static final int VERIFY_CODE_TTL_MINUTES = 5;

	private final UserRepository userRepository;
	private final TOTPUtil tOTPUtil;
	public VerifyCodeServiceImpl(UserRepository userRepository, TOTPUtil tOTPUtil) {
		this.userRepository = userRepository;
		this.tOTPUtil = tOTPUtil;
	}

	@Transactional
	public Optional<VerifyCodeModel> createCode(Long idCompany, String company, String coduser) throws GenericAuthServiceException {
		String code = this.tOTPUtil.generateCode();
		this.userRepository.updateVerifyCode(idCompany, coduser, code);
		return Optional.of(new VerifyCodeModel(company, coduser, code));
	}

	@Transactional
	public Optional<UserEntity> verifyCode(String company, String coduser, String secretCode) throws GenericAuthServiceException {
		UserEntity userEntity = this.userRepository.findByCompanyAndUsername(company, coduser)
				.orElseThrow(() -> new GenericAuthServiceException(INVALID_CREDENTIALS, "USER OR COMPANY NOT EXISTS"));
		if (!StringUtils.hasText(secretCode)
				|| this.userRepository.countValidVerifyCode(userEntity.getIdCompany(), userEntity.getUsername(), secretCode, VERIFY_CODE_TTL_MINUTES) == 0) {
			throw new GenericAuthServiceException(INVALID_VERIFY_CODE_MESSAGE, "INVALID OR EXPIRED VERIFY CODE");
		}
		// One-time code
		this.userRepository.clearVerifyCode(userEntity.getIdCompany(), userEntity.getUsername());
		return Optional.of(userEntity);
	}
}
