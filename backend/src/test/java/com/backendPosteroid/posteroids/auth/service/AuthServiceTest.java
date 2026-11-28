package com.backendPosteroid.posteroids.auth.service;

import com.backendPosteroid.posteroids.auth.entity.AppUser;
import com.backendPosteroid.posteroids.auth.repository.AppUserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {
    @Mock AppUserRepository users;
    @Mock JwtService jwtService;

    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
    private AuthService service;

    @BeforeEach
    void setUp() {
        service = new AuthService(users, passwordEncoder, jwtService);
    }

    @Test
    void registrationCreatesHashedAccountAndReturnsSession() {
        when(users.save(any(AppUser.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(jwtService.createToken(any(AppUser.class))).thenReturn("signed-jwt");

        AuthService.AuthResponse response = service.register(" Person@Example.com ", "  Person  ", "secure-pass-123");

        assertEquals("signed-jwt", response.token());
        assertEquals("person@example.com", response.email());
        ArgumentCaptor<AppUser> userCaptor = ArgumentCaptor.forClass(AppUser.class);
        verify(users).save(userCaptor.capture());
        AppUser saved = userCaptor.getValue();
        assertEquals("person@example.com", saved.getEmail());
        assertEquals("Person", saved.getDisplayName());
        assertTrue(passwordEncoder.matches("secure-pass-123", saved.getPasswordHash()));
    }

    @Test
    void passwordLoginReturnsSessionForCorrectCredentials() {
        AppUser verified = new AppUser("person@example.com", "Person", passwordEncoder.encode("secure-pass-123"));
        when(users.findByEmailIgnoreCase("person@example.com")).thenReturn(Optional.of(verified));
        when(jwtService.createToken(verified)).thenReturn("signed-jwt");

        AuthService.AuthResponse response = service.login("person@example.com", "secure-pass-123");
        assertEquals("signed-jwt", response.token());
    }

}
