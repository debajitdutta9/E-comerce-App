package com.shopnest.api.auth;

import java.util.List;
import java.util.Locale;

import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.shopnest.api.security.TokenService;

@Service
public class AuthService {

    private final JdbcTemplate jdbcTemplate;
    private final PasswordEncoder passwordEncoder;
    private final TokenService tokenService;

    public AuthService(JdbcTemplate jdbcTemplate, PasswordEncoder passwordEncoder, TokenService tokenService) {
        this.jdbcTemplate = jdbcTemplate;
        this.passwordEncoder = passwordEncoder;
        this.tokenService = tokenService;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        Integer matches = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM users WHERE email = ?", Integer.class, email);
        if (matches != null && matches > 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "An account with that email already exists.");
        }

        jdbcTemplate.update("""
                INSERT INTO users (full_name, email, password_hash, phone)
                VALUES (?, ?, ?, ?)
                """,
                request.fullName().trim(),
                email,
                passwordEncoder.encode(request.password()),
                request.phone() == null ? null : request.phone().trim());
        long userId = jdbcTemplate.queryForObject("SELECT id FROM users WHERE email = ?", Long.class, email);
        long customerRoleId = jdbcTemplate.queryForObject(
                "SELECT id FROM roles WHERE name = 'CUSTOMER'", Long.class);
        jdbcTemplate.update("INSERT INTO user_roles (user_id, role_id) VALUES (?, ?)", userId, customerRoleId);
        return authenticatedUser(userId);
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        List<Credential> credentials = jdbcTemplate.query("""
                SELECT id, full_name, email, password_hash, phone, status
                FROM users
                WHERE email = ?
                """,
                (result, rowNumber) -> new Credential(
                        result.getLong("id"),
                        result.getString("full_name"),
                        result.getString("email"),
                        result.getString("password_hash"),
                        result.getString("phone"),
                        result.getString("status")),
                email);
        if (credentials.isEmpty()
                || !"ACTIVE".equals(credentials.getFirst().status())
                || !passwordEncoder.matches(request.password(), credentials.getFirst().passwordHash())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Email or password is incorrect.");
        }
        return authenticatedUser(credentials.getFirst().id());
    }

    @Transactional(readOnly = true)
    public UserView getProfile(long userId) {
        List<UserView> users = jdbcTemplate.query("""
                SELECT id, full_name, email, phone, status
                FROM users
                WHERE id = ?
                """,
                (result, rowNumber) -> new UserView(
                        result.getLong("id"),
                        result.getString("full_name"),
                        result.getString("email"),
                        result.getString("phone"),
                        getRoles(result.getLong("id"))),
                userId);
        if (users.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Account not found.");
        }
        return users.getFirst();
    }

    @Transactional
    public void changePassword(long userId, String currentPassword, String newPassword) {
        List<String> hashes = jdbcTemplate.queryForList(
                "SELECT password_hash FROM users WHERE id = ? AND status = 'ACTIVE'",
                String.class,
                userId);
        if (hashes.isEmpty() || !passwordEncoder.matches(currentPassword, hashes.getFirst())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Current password is incorrect.");
        }
        jdbcTemplate.update(
                "UPDATE users SET password_hash = ? WHERE id = ?",
                passwordEncoder.encode(newPassword),
                userId);
    }

    private AuthResponse authenticatedUser(long userId) {
        UserView user = getProfile(userId);
        return new AuthResponse(tokenService.issue(user.id(), user.email(), user.roles()), user);
    }

    private List<String> getRoles(long userId) {
        return jdbcTemplate.queryForList("""
                SELECT r.name
                FROM roles r
                JOIN user_roles ur ON ur.role_id = r.id
                WHERE ur.user_id = ?
                ORDER BY r.name
                """,
                String.class,
                userId);
    }

    private record Credential(long id, String name, String email, String passwordHash, String phone, String status) {}

    public record RegisterRequest(
            String fullName,
            String email,
            String password,
            String phone) {}

    public record LoginRequest(String email, String password) {}

    public record UserView(long id, String fullName, String email, String phone, List<String> roles) {}

    public record AuthResponse(String token, UserView user) {}
}
