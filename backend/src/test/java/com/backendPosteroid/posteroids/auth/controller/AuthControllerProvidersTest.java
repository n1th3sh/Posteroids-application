package com.backendPosteroid.posteroids.auth.controller;

import com.backendPosteroid.posteroids.auth.repository.AppUserRepository;
import com.backendPosteroid.posteroids.auth.service.AuthService;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;

class AuthControllerProvidersTest {
    @Test
    void providerEndpointReflectsWhetherGoogleProfileIsEnabled() {
        var authService = mock(AuthService.class);
        var users = mock(AppUserRepository.class);

        assertEquals(Map.of("google", false), new AuthController(authService, users, false).providers());
        assertEquals(Map.of("google", true), new AuthController(authService, users, true).providers());
    }
}
