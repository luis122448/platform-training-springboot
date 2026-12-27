package luis122448.platformtraining.security.authentication.component;

import io.jsonwebtoken.*;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import luis122448.platformtraining.security.authentication.user.UserDetailsCustom;
import luis122448.platformtraining.security.authentication.user.UserDetailsServiceCustom;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.nio.charset.StandardCharsets;
import java.security.Key;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

import static luis122448.platformtraining.security.authentication.constant.AUTHConstant.*;

@Slf4j
@Component
public class JWTUtils {

    private static final int HS512_MIN_KEY_BYTES = 64;

    private final UserDetailsServiceCustom userDetailsServiceCustom;
    private final Key signingKey;

    public JWTUtils(UserDetailsServiceCustom userDetailsServiceCustom,
                    @Value("${app.jwt.secret:}") String jwtSecret) {
        this.userDetailsServiceCustom = userDetailsServiceCustom;
        this.signingKey = buildKey(jwtSecret);
    }

    private static Key buildKey(String jwtSecret) {
        if (!StringUtils.hasText(jwtSecret)) {
            log.warn("JWT_SECRET is not set, using the built-in fallback key (demo only)");
            return Keys.hmacShaKeyFor(Decoders.BASE64.decode(SUPER_SECRET_KEY));
        }
        byte[] bytes = jwtSecret.getBytes(StandardCharsets.UTF_8);
        if (bytes.length < HS512_MIN_KEY_BYTES) {
            // Stretch short secrets to the 512-bit minimum required by HS512
            log.warn("JWT_SECRET is shorter than 64 bytes, deriving a key with SHA-512");
            try {
                bytes = MessageDigest.getInstance("SHA-512").digest(bytes);
            } catch (NoSuchAlgorithmException e) {
                throw new IllegalStateException(e);
            }
        }
        return Keys.hmacShaKeyFor(bytes);
    }

    public String generateJwtToken(String company, String username, Boolean isRefreshToken) {
        UserDetailsCustom userDetailsCustom = this.userDetailsServiceCustom.loadUserByUsernameAndCompany(company, username);
        return generateJwtToken(userDetailsCustom, isRefreshToken);
    }

    public String generateJwtToken(UserDetailsCustom userDetailsCustom, Boolean isRefreshToken) {
        long time = Boolean.TRUE.equals(isRefreshToken) ? TOKEN_EXPIRATION_TIME_REFRESH_TOKEN : TOKEN_EXPIRATION_TIME_TOKEN;

        Map<String, Object> tokenData = new HashMap<>();
        tokenData.put(AUTHORITIES, userDetailsCustom.getAuthorities());
        tokenData.put(ID_COMPANY, userDetailsCustom.getIdCompany());
        tokenData.put(ID_USER, userDetailsCustom.getIdUser());
        tokenData.put(COMPANY, userDetailsCustom.getCompany());
        tokenData.put(USERNAME, userDetailsCustom.getUsername());
        tokenData.put(TOKEN_TYPE, Boolean.TRUE.equals(isRefreshToken) ? TOKEN_TYPE_REFRESH : TOKEN_TYPE_ACCESS);

        return Jwts
                .builder()
                .setClaims(tokenData)
                .setSubject(userDetailsCustom.getUsername())
                .setIssuedAt(new Date())
                .setIssuer(ISSUER_INFO)
                .setExpiration(new Date(System.currentTimeMillis() + time))
                .signWith(signingKey, SignatureAlgorithm.HS512)
                .compact();
    }

    /**
     * Parses and validates the token (signature + expiration).
     * Throws a JwtException (or IllegalArgumentException for empty input) when invalid.
     */
    public Map<String, Object> getDataJwtToken(String token) throws JwtException, IllegalArgumentException {
        try {
            Claims claims = Jwts.parserBuilder()
                    .setSigningKey(signingKey)
                    .build()
                    .parseClaimsJws(token)
                    .getBody();
            return new HashMap<>(claims);
        } catch (JwtException | IllegalArgumentException e) {
            throw e;
        } catch (RuntimeException e) {
            // jjwt 0.11 can throw ClassCastException & co. on garbage input
            throw new MalformedJwtException("MALFORMED TOKEN", e);
        }
    }

    public boolean validateJwtToken(String authToken) {
        try {
            getDataJwtToken(authToken);
            return true;
        } catch (JwtException | IllegalArgumentException e) {
            log.debug("Invalid JWT: {}", e.getMessage());
            return false;
        }
    }

    public String parseJwt(HttpServletRequest httpServletRequest) {
        String headerAuth = httpServletRequest.getHeader(HEADER_AUTHORIZATION_KEY);
        if (StringUtils.hasText(headerAuth) && headerAuth.startsWith(TOKEN_BEARER_PREFIX)) {
            return headerAuth.substring(TOKEN_BEARER_PREFIX.length()).trim();
        }
        return null;
    }
}
