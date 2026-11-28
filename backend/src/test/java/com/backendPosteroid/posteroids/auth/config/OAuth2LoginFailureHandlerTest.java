package com.backendPosteroid.posteroids.auth.config;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.BadCredentialsException;

import static org.junit.jupiter.api.Assertions.assertEquals;

class OAuth2LoginFailureHandlerTest {
    @Test
    void redirectsToConfiguredLoginPageWithoutExposingProviderError() throws Exception {
        var handler = new OAuth2LoginFailureHandler("https://posteroids.example/");
        var response = new MockHttpServletResponse();

        handler.onAuthenticationFailure(new MockHttpServletRequest(), response,
                new BadCredentialsException("provider response contained private data"));

        assertEquals("https://posteroids.example/login?oauthError=google_failed", response.getRedirectedUrl());
    }
}
