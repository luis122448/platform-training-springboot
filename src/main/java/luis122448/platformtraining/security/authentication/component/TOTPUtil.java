package luis122448.platformtraining.security.authentication.component;

import java.security.SecureRandom;

import de.taimos.totp.TOTP;
import org.apache.commons.codec.binary.Base32;
import org.apache.commons.codec.binary.Hex;
import org.springframework.stereotype.Component;

import static luis122448.platformtraining.security.authentication.constant.AUTHConstant.TOTP_KEY;

@Component
public class TOTPUtil {

	private static final SecureRandom RANDOM = new SecureRandom();

	// Random per-login code; it is stored per user with a TTL and validated against that value
	public String generateCode() {
		return String.format("%06d", RANDOM.nextInt(1_000_000));
	}

	public Boolean verifyCode(String code) {
		Base32 base32 = new Base32();
		byte[] bytes = base32.decode(TOTP_KEY);
		String hexKey = Hex.encodeHexString(bytes);
		return TOTP.validate(hexKey, code);
	}
}
