package com.backendPosteroid.posteroids.auth.config;

import com.backendPosteroid.posteroids.auth.entity.AppUser;
import com.backendPosteroid.posteroids.auth.service.AuthService;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.oauth2.core.user.DefaultOAuth2User;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

class OAuth2LoginSuccessHandlerTest {
    private final AuthService authService = mock(AuthService.class);
    private final OAuth2LoginSuccessHandler handler = new OAuth2LoginSuccessHandler(authService,
            "https://posteroids.example/");

    @Test
    void redirectsVerifiedGoogleAccountToFrontendWithJwtInFragment() throws Exception {
        var googleUser = googleUser("person@example.com", true);
        var authentication = new UsernamePasswordAuthenticationToken(googleUser, null, AuthorityUtils.NO_AUTHORITIES);
        var appUser = new AppUser("person@example.com", "Person", null, true);
        when(authService.findOrCreateGoogleUser("person@example.com", "Person")).thenReturn(appUser);
        when(authService.response(appUser)).thenReturn(new AuthService.AuthResponse(
                "header.payload.signature", "person@example.com", "Person", "USER"));
        var response = new MockHttpServletResponse();

        handler.onAuthenticationSuccess(new MockHttpServletRequest(), response, authentication);

        assertEquals("https://posteroids.example/auth/callback#token=header.payload.signature", response.getRedirectedUrl());
        verify(authService).findOrCreateGoogleUser("person@example.com", "Person");
    }

    @Test
    void rejectsGoogleIdentityWithoutVerifiedEmail() throws Exception {
        var authentication = new UsernamePasswordAuthenticationToken(googleUser("person@example.com", false),
                null, AuthorityUtils.NO_AUTHORITIES);
        var response = new MockHttpServletResponse();

        handler.onAuthenticationSuccess(new MockHttpServletRequest(), response, authentication);

        assertEquals("https://posteroids.example/login?oauthError=unverified_email", response.getRedirectedUrl());
        verifyNoInteractions(authService);
    }

    private DefaultOAuth2User googleUser(String email, boolean emailVerified) {
        return new DefaultOAuth2User(AuthorityUtils.NO_AUTHORITIES,
                Map.of("sub", "google-subject", "email", email, "name", "Person", "email_verified", emailVerified),
                "sub");
    }
}
