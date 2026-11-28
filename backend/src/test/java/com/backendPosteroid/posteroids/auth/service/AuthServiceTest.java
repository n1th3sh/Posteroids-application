package com.backendPosteroid.posteroids.auth.service;

import com.backendPosteroid.posteroids.auth.entity.AppUser;
import com.backendPosteroid.posteroids.auth.entity.EmailVerificationCode;
import com.backendPosteroid.posteroids.auth.repository.AppUserRepository;
import com.backendPosteroid.posteroids.auth.repository.EmailVerificationCodeRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {
    @Mock AppUserRepository users;
    @Mock EmailVerificationCodeRepository codes;
    @Mock JavaMailSender mailSender;
    @Mock JwtService jwtService;

    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
    private AuthService service;

    @BeforeEach
    void setUp() {
        service = new AuthService(users, codes, passwordEncoder, mailSender, jwtService,
                10, "no-reply@example.test", false);
    }

    @Test
    void registrationCreatesPendingAccountAndEmailsHashedVerificationCode() {
        when(users.existsByEmailIgnoreCase("person@example.com")).thenReturn(false);
        when(users.save(any(AppUser.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(codes.save(any(EmailVerificationCode.class))).thenAnswer(invocation -> invocation.getArgument(0));

        service.register(" Person@Example.com ", "  Person  ", "secure-pass-123");

        ArgumentCaptor<AppUser> userCaptor = ArgumentCaptor.forClass(AppUser.class);
        verify(users).save(userCaptor.capture());
        assertEquals("person@example.com", userCaptor.getValue().getEmail());
        assertEquals("Person", userCaptor.getValue().getDisplayName());
        assertFalse(userCaptor.getValue().isEmailVerified());
        assertTrue(passwordEncoder.matches("secure-pass-123", userCaptor.getValue().getPasswordHash()));

        ArgumentCaptor<EmailVerificationCode> codeCaptor = ArgumentCaptor.forClass(EmailVerificationCode.class);
        verify(codes).save(codeCaptor.capture());
        assertFalse(codeCaptor.getValue().getCodeHash().matches("\\d{6}"));
        assertTrue(codeCaptor.getValue().getExpiresAt().isAfter(Instant.now()));

        ArgumentCaptor<SimpleMailMessage> mailCaptor = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender).send(mailCaptor.capture());
        assertArrayEquals(new String[]{"person@example.com"}, mailCaptor.getValue().getTo());
        Matcher mailedCode = Pattern.compile("is (\\d{6})\\.").matcher(mailCaptor.getValue().getText());
        assertTrue(mailedCode.find(), "mail should contain a six-digit verification code");
        assertTrue(passwordEncoder.matches(mailedCode.group(1), codeCaptor.getValue().getCodeHash()));
    }

    @Test
    void registrationReportsUnavailableMailWithoutLeakingProviderError() {
        when(users.existsByEmailIgnoreCase("person@example.com")).thenReturn(false);
        when(users.save(any(AppUser.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(codes.save(any(EmailVerificationCode.class))).thenAnswer(invocation -> invocation.getArgument(0));
        doThrow(new MailSendException("provider secret detail"))
                .when(mailSender).send(any(SimpleMailMessage.class));

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.register("person@example.com", "Person", "secure-pass-123"));

        assertEquals(HttpStatus.SERVICE_UNAVAILABLE.value(), error.getStatusCode().value());
        assertTrue(error.getReason().contains("Email delivery is temporarily unavailable"));
        assertFalse(error.getReason().contains("provider secret detail"));
    }

    @Test
    void successfulVerificationMarksAccountVerifiedDeletesCodeAndReturnsSession() {
        AppUser user = new AppUser("person@example.com", "Person", passwordEncoder.encode("secure-pass-123"), false);
        EmailVerificationCode code = new EmailVerificationCode("person@example.com",
                passwordEncoder.encode("123456"), Instant.now().plusSeconds(300));
        when(users.findByEmailIgnoreCase("person@example.com")).thenReturn(Optional.of(user));
        when(codes.findTopByEmailOrderByCreatedAtDesc("person@example.com")).thenReturn(Optional.of(code));
        when(jwtService.createToken(user)).thenReturn("signed-jwt");

        AuthService.AuthResponse response = service.verifyEmail("PERSON@example.com", "123456");

        assertTrue(user.isEmailVerified());
        assertEquals("signed-jwt", response.token());
        assertEquals("person@example.com", response.email());
        verify(users).save(user);
        verify(codes).deleteByEmail("person@example.com");
    }

    @Test
    void incorrectVerificationCodeIncrementsAttemptCount() {
        AppUser user = new AppUser("person@example.com", "Person", "password-hash", false);
        EmailVerificationCode code = new EmailVerificationCode("person@example.com",
                passwordEncoder.encode("123456"), Instant.now().plusSeconds(300));
        when(users.findByEmailIgnoreCase("person@example.com")).thenReturn(Optional.of(user));
        when(codes.findTopByEmailOrderByCreatedAtDesc("person@example.com")).thenReturn(Optional.of(code));

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.verifyEmail("person@example.com", "000000"));

        assertEquals(HttpStatus.BAD_REQUEST.value(), error.getStatusCode().value());
        assertEquals(1, code.getFailedAttempts());
        verify(codes).save(code);
        assertFalse(user.isEmailVerified());
    }

    @Test
    void passwordLoginRequiresVerifiedEmailAndReturnsSessionForVerifiedUser() {
        AppUser pending = new AppUser("person@example.com", "Person", passwordEncoder.encode("secure-pass-123"), false);
        when(users.findByEmailIgnoreCase("person@example.com")).thenReturn(Optional.of(pending));

        ResponseStatusException pendingError = assertThrows(ResponseStatusException.class,
                () -> service.login("person@example.com", "secure-pass-123"));
        assertEquals(HttpStatus.FORBIDDEN.value(), pendingError.getStatusCode().value());

        AppUser verified = new AppUser("person@example.com", "Person", passwordEncoder.encode("secure-pass-123"), true);
        when(users.findByEmailIgnoreCase("person@example.com")).thenReturn(Optional.of(verified));
        when(jwtService.createToken(verified)).thenReturn("signed-jwt");

        AuthService.AuthResponse response = service.login("person@example.com", "secure-pass-123");
        assertEquals("signed-jwt", response.token());
    }

    @Test
    void googleAccountProvisioningCreatesVerifiedPasswordlessUser() {
        when(users.findByEmailIgnoreCase("person@example.com")).thenReturn(Optional.empty());
        when(users.save(any(AppUser.class))).thenAnswer(invocation -> invocation.getArgument(0));

        AppUser user = service.findOrCreateGoogleUser(" Person@Example.com ", "Person");

        assertEquals("person@example.com", user.getEmail());
        assertEquals("Person", user.getDisplayName());
        assertNull(user.getPasswordHash());
        assertTrue(user.isEmailVerified());
    }
}
