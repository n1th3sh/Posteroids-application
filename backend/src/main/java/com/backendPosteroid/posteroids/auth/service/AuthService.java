package com.backendPosteroid.posteroids.auth.service;

import com.backendPosteroid.posteroids.auth.entity.AppUser;
import com.backendPosteroid.posteroids.auth.repository.AppUserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.util.Locale;

@Service
public class AuthService {
    private final AppUserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(AppUserRepository users, PasswordEncoder passwordEncoder, JwtService jwtService) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @Transactional
    public AuthResponse register(String emailValue, String displayNameValue, String password) {
        String email = normalizeEmail(emailValue);
        String displayName = displayNameValue == null ? "" : displayNameValue.trim();
        if (!email.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) badRequest("Enter a valid email address");
        if (displayName.isBlank() || displayName.length() > 100) badRequest("Name must be between 1 and 100 characters");
        if (password == null || password.length() < 8 || password.length() > 72) badRequest("Password must be between 8 and 72 characters");
        AppUser existing = users.findByEmailIgnoreCase(email).orElse(null);
        if (existing != null) {
            if (existing.getPasswordHash() == null) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "This email belongs to an account without a password. Contact the store administrator to restore access.");
            }
            // Recover accounts created by an earlier attempt that saved the row
            // but failed before returning its JWT session.
            if (passwordEncoder.matches(password, existing.getPasswordHash())) return response(existing);
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "An account already exists for this email. Sign in with its password.");
        }

        AppUser user = users.save(new AppUser(email, displayName, passwordEncoder.encode(password)));
        return response(user);
    }

    public AuthResponse login(String emailValue, String password) {
        AppUser user = users.findByEmailIgnoreCase(normalizeEmail(emailValue)).orElse(null);
        if (user == null || user.getPasswordHash() == null || !passwordEncoder.matches(password == null ? "" : password, user.getPasswordHash())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid email or password");
        }
        return response(user);
    }

    public AuthResponse response(AppUser user) { return new AuthResponse(jwtService.createToken(user), user.getEmail(), user.getDisplayName(), user.getRole()); }

    private String normalizeEmail(String email) { return email == null ? "" : email.trim().toLowerCase(Locale.ROOT); }
    private void badRequest(String message) { throw new ResponseStatusException(HttpStatus.BAD_REQUEST, message); }

    public record AuthResponse(String token, String email, String name, String role) {}
}
