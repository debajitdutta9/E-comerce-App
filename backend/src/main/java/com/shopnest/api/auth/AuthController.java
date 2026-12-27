package com.shopnest.api.auth;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.PutMapping;

import com.shopnest.api.auth.AuthService.AuthResponse;
import com.shopnest.api.auth.AuthService.LoginRequest;
import com.shopnest.api.auth.AuthService.RegisterRequest;
import com.shopnest.api.auth.AuthService.UserView;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    public AuthResponse register(@Valid @RequestBody RegisterBody body) {
        return authService.register(new RegisterRequest(
                body.fullName(), body.email(), body.password(), body.phone()));
    }

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginBody body) {
        return authService.login(new LoginRequest(body.email(), body.password()));
    }

    @GetMapping("/me")
    public UserView me(@AuthenticationPrincipal Long userId) {
        return authService.getProfile(userId);
    }

    @PutMapping("/password")
    public void changePassword(
            @AuthenticationPrincipal Long userId,
            @Valid @RequestBody PasswordBody body) {
        authService.changePassword(userId, body.currentPassword(), body.newPassword());
    }

    public record RegisterBody(
            @NotBlank @Size(max = 160) String fullName,
            @NotBlank @Email @Size(max = 190) String email,
            @NotBlank @Size(min = 8, max = 72) String password,
            @Size(max = 30) String phone) {}

    public record LoginBody(
            @NotBlank @Email @Size(max = 190) String email,
            @NotBlank @Size(max = 72) String password) {}

    public record PasswordBody(
            @NotBlank @Size(max = 72) String currentPassword,
            @NotBlank @Size(min = 8, max = 72) String newPassword) {}
}
