package edu.northstar.school.security;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {
    private final AppUserRepository users;
    private final PasswordEncoder passwords;
    private final TokenService tokens;
    private final TotpService totp;

    public AuthController(AppUserRepository users, PasswordEncoder passwords, TokenService tokens, TotpService totp) {
        this.users = users; this.passwords = passwords; this.tokens = tokens; this.totp = totp;
    }

    public record LoginRequest(@NotBlank String username, @NotBlank String password) { }
    public record TokenResponse(String token, String tokenType, long expiresInSeconds, String username,
                                String displayName, String role, boolean mfaRequired, String mfaToken) { }
    public record MeResponse(String username, String displayName, String role, boolean mfaEnabled) { }
    public record MfaVerifyRequest(@NotBlank String mfaToken, @NotBlank String code) { }
    public record MfaSetupResponse(String secret, String otpauthUri) { }
    public record MfaCodeRequest(@NotBlank String code) { }

    @PostMapping("/login")
    public TokenResponse login(@Valid @RequestBody LoginRequest request) {
        AppUser user = users.findByUsername(request.username().trim().toLowerCase())
                .orElseThrow(() -> new BadCredentialsException("Invalid username or password"));
        if (!passwords.matches(request.password(), user.getPasswordHash())) {
            throw new BadCredentialsException("Invalid username or password");
        }
        if (user.isMfaEnabled()) {
            // Password step passed — the caller must complete the TOTP step via /auth/mfa/verify.
            return new TokenResponse(null, null, 0, null, null, null, true, tokens.issueMfaChallenge(user));
        }
        return fullToken(user);
    }

    /** Second login step: exchange a valid MFA challenge + authenticator code for a bearer token. */
    @PostMapping("/mfa/verify")
    public TokenResponse verifyMfa(@Valid @RequestBody MfaVerifyRequest request) {
        String username = tokens.verifyMfaChallenge(request.mfaToken())
                .orElseThrow(() -> new BadCredentialsException("MFA session expired — sign in again"));
        AppUser user = users.findByUsername(username)
                .orElseThrow(() -> new BadCredentialsException("Invalid username or password"));
        if (!user.isMfaEnabled() || !totp.verify(user.getTotpSecret(), request.code())) {
            throw new BadCredentialsException("Invalid authenticator code");
        }
        return fullToken(user);
    }

    /** Starts MFA setup for the signed-in user: generates a secret (not yet active). */
    @PostMapping("/mfa/setup")
    public MfaSetupResponse setupMfa(Authentication authentication) {
        AppUser user = currentUser(authentication);
        String secret = totp.generateSecret();
        user.prepareMfa(secret);
        users.save(user);
        return new MfaSetupResponse(secret, totp.otpauthUri("Northstar", user.getUsername(), secret));
    }

    /** Confirms setup: MFA activates once the user proves they can generate valid codes. */
    @PostMapping("/mfa/enable")
    public MeResponse enableMfa(Authentication authentication, @Valid @RequestBody MfaCodeRequest request) {
        AppUser user = currentUser(authentication);
        if (user.getTotpSecret() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Start MFA setup first");
        }
        if (!totp.verify(user.getTotpSecret(), request.code())) {
            throw new BadCredentialsException("Invalid authenticator code");
        }
        user.confirmMfa();
        users.save(user);
        return toMe(user);
    }

    /** Disables MFA for the signed-in user, verified by a current code. */
    @PostMapping("/mfa/disable")
    public MeResponse disableMfa(Authentication authentication, @Valid @RequestBody MfaCodeRequest request) {
        AppUser user = currentUser(authentication);
        if (user.isMfaEnabled() && !totp.verify(user.getTotpSecret(), request.code())) {
            throw new BadCredentialsException("Invalid authenticator code");
        }
        user.disableMfa();
        users.save(user);
        return toMe(user);
    }

    @GetMapping("/me")
    public MeResponse me(Authentication authentication) {
        return toMe(currentUser(authentication));
    }

    private AppUser currentUser(Authentication authentication) {
        return users.findByUsername(authentication.getName())
                .orElseThrow(() -> new BadCredentialsException("Unknown user"));
    }

    private TokenResponse fullToken(AppUser user) {
        return new TokenResponse(tokens.issue(user), "Bearer", tokens.getTtlSeconds(),
                user.getUsername(), user.getDisplayName(), user.getRole().name(), false, null);
    }

    private MeResponse toMe(AppUser user) {
        return new MeResponse(user.getUsername(), user.getDisplayName(), user.getRole().name(), user.isMfaEnabled());
    }
}
