package com.backendPosteroid.posteroids.auth.config;

import com.backendPosteroid.posteroids.auth.service.AuthService;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

@Component
public class OAuth2LoginSuccessHandler implements AuthenticationSuccessHandler {
    private static final Logger log = LoggerFactory.getLogger(OAuth2LoginSuccessHandler.class);
    private final AuthService authService;
    private final String frontendUrl;
    public OAuth2LoginSuccessHandler(AuthService authService, @Value("${app.frontend-url}") String frontendUrl) {
        this.authService = authService;
        this.frontendUrl = frontendUrl;
    }

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response, Authentication authentication)
            throws IOException, ServletException {
        OAuth2User principal = (OAuth2User) authentication.getPrincipal();
        if (!Boolean.TRUE.equals(principal.getAttribute("email_verified"))) {
            redirectToLogin(response, "unverified_email");
            return;
        }

        String email = principal.getAttribute("email");
        if (email == null || email.isBlank()) {
            redirectToLogin(response, "missing_email");
            return;
        }

        try {
            var user = authService.findOrCreateGoogleUser(email, principal.getAttribute("name"));
            String token = authService.response(user).token();
            // Put the app JWT in the URL fragment, which is not
            // sent to the API server in HTTP requests or Referer headers.
            response.sendRedirect(frontendUrl.replaceAll("/+$", "") + "/auth/callback#token=" +
                    URLEncoder.encode(token, StandardCharsets.UTF_8));
        } catch (RuntimeException exception) {
            log.error("Could not finish Google sign-in", exception);
            redirectToLogin(response, "google_failed");
        }
    }

    private void redirectToLogin(HttpServletResponse response, String error) throws IOException {
        response.sendRedirect(frontendUrl.replaceAll("/+$", "") + "/login?oauthError=" + error);
    }
}
