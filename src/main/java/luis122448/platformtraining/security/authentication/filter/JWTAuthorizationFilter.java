package luis122448.platformtraining.security.authentication.filter;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import luis122448.platformtraining.security.authentication.component.JWTUtils;
import luis122448.platformtraining.security.authentication.user.UserDetailsCustom;
import luis122448.platformtraining.security.authentication.user.UserDetailsServiceCustom;
import luis122448.platformtraining.util.object.api.ApiResponseObject;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Optional;

import static luis122448.platformtraining.security.authentication.constant.AUTHConstant.*;

@Slf4j
public class JWTAuthorizationFilter extends OncePerRequestFilter {

    @Autowired
    private UserDetailsServiceCustom userDetailsServiceCustom;
    @Autowired
    private JWTUtils jwtUtils;
    @Autowired
    private ObjectMapper objectMapper;

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        // Public endpoints never need a token (a stale one must not block login/refresh)
        String path = request.getServletPath();
        return "OPTIONS".equalsIgnoreCase(request.getMethod())
                || path.startsWith(API_AUTH + "/")
                || path.startsWith("/actuator/");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain) throws ServletException, IOException {
        String jwt = this.jwtUtils.parseJwt(request);
        if (jwt == null) {
            filterChain.doFilter(request, response);
            return;
        }
        try {
            Map<String, Object> tokenData = this.jwtUtils.getDataJwtToken(jwt);
            if (TOKEN_TYPE_REFRESH.equals(tokenData.get(TOKEN_TYPE))) {
                throw new JwtException("REFRESH TOKEN USED AS ACCESS TOKEN");
            }
            String company = String.valueOf(tokenData.get(COMPANY));
            String username = String.valueOf(tokenData.get(USERNAME));

            UserDetailsCustom userDetailsCustom = this.userDetailsServiceCustom.loadUserByUsernameAndCompany(company, username);

            UsernamePasswordAuthenticationToken authenticationToken = new UsernamePasswordAuthenticationToken(
                    userDetailsCustom, null, userDetailsCustom.getAuthorities()
            );
            authenticationToken.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
            SecurityContextHolder.getContext().setAuthentication(authenticationToken);
        } catch (ExpiredJwtException e) {
            writeUnauthorized(response, INVALID_TOKEN, "TOKEN EXPIRED");
            return;
        } catch (JwtException | IllegalArgumentException | UsernameNotFoundException e) {
            writeUnauthorized(response, INVALID_TOKEN, "INVALID TOKEN: " + e.getMessage());
            return;
        }
        filterChain.doFilter(request, response);
    }

    private void writeUnauthorized(HttpServletResponse response, String message, String logMessage) throws IOException {
        SecurityContextHolder.clearContext();
        ApiResponseObject<?> apiResponseObject = new ApiResponseObject<Object>(-401, message, logMessage, Optional.empty());
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.getWriter().write(objectMapper.writeValueAsString(apiResponseObject));
    }

}
