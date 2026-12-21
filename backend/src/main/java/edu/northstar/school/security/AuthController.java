package edu.northstar.school.security;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {
    private final AppUserRepository users;
    private final PasswordEncoder passwords;
    private final TokenService tokens;

    public AuthController(AppUserRepository users, PasswordEncoder passwords, TokenService tokens) {
        this.users = users; this.passwords = passwords; this.tokens = tokens;
    }

    public record LoginRequest(@NotBlank String username, @NotBlank String password) { }
    public record TokenResponse(String token, String tokenType, long expiresInSeconds, String username, String displayName, String role) { }
    public record MeResponse(String username, String displayName, String role) { }

    @PostMapping("/login")
    public TokenResponse login(@Valid @RequestBody LoginRequest request) {
        AppUser user = users.findByUsername(request.username().trim().toLowerCase())
                .orElseThrow(() -> new BadCredentialsException("Invalid username or password"));
        if (!passwords.matches(request.password(), user.getPasswordHash())) {
            throw new BadCredentialsException("Invalid username or password");
        }
        return new TokenResponse(tokens.issue(user), "Bearer", tokens.getTtlSeconds(),
                user.getUsername(), user.getDisplayName(), user.getRole().name());
    }

    @GetMapping("/me")
    public MeResponse me(Authentication authentication) {
        String username = authentication.getName();
        AppUser user = users.findByUsername(username)
                .orElseThrow(() -> new BadCredentialsException("Unknown user"));
        return new MeResponse(user.getUsername(), user.getDisplayName(), user.getRole().name());
    }
}
