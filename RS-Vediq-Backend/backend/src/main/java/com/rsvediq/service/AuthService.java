package com.rsvediq.service;

import com.rsvediq.dto.Dtos.ChangePasswordRequest;
import com.rsvediq.dto.Dtos.LoginRequest;
import com.rsvediq.dto.Dtos.ProfileRequest;
import com.rsvediq.dto.Views.AdminUserView;
import com.rsvediq.dto.Views.LoginResponse;
import com.rsvediq.entity.AdminUser;
import com.rsvediq.exception.ApiException;
import com.rsvediq.repository.AdminUserRepository;
import com.rsvediq.security.JwtService;
import com.rsvediq.security.LoginRateLimiter;
import com.rsvediq.security.TotpService;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
public class AuthService {

    /** Used to spend the same time on unknown emails as on wrong passwords. */
    private volatile String dummyHash;

    private final AdminUserRepository admins;
    private final PasswordEncoder encoder;
    private final JwtService jwt;
    private final LoginRateLimiter limiter;
    private final ActivityService activity;
    private final TotpService totp;

    public AuthService(AdminUserRepository admins, PasswordEncoder encoder, JwtService jwt,
                       LoginRateLimiter limiter, ActivityService activity, TotpService totp) {
        this.admins = admins;
        this.encoder = encoder;
        this.jwt = jwt;
        this.limiter = limiter;
        this.activity = activity;
        this.totp = totp;
    }

    /** Returns either a LoginResponse, or a TwoFactorChallenge when 2-step login is on. */
    @Transactional
    public Object login(LoginRequest req, String ip) {
        String email = req.email().strip().toLowerCase();
        limiter.check(ip, email);
        AdminUser user = admins.findByEmailIgnoreCase(email).orElse(null);
        boolean ok;
        if (user != null) {
            ok = encoder.matches(req.password(), user.getPasswordHash());
        } else {
            if (dummyHash == null) {
                dummyHash = encoder.encode("timing-equaliser");
            }
            encoder.matches(req.password(), dummyHash);
            ok = false;
        }
        if (!ok) {
            limiter.failed(ip, email);
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Wrong email or password");
        }
        if (!user.isActive()) {
            throw new ApiException(HttpStatus.FORBIDDEN, "This admin account is switched off. Ask the main admin.");
        }
        if (user.isTotpEnabled()) {
            return new com.rsvediq.dto.Views.TwoFactorChallenge(true, jwt.issueChallenge(user));
        }
        limiter.succeeded(ip, email);
        user.setLastLoginAt(LocalDateTime.now());
        activity.record("LOGIN", "Admin", user.getId(), user.getEmail() + " from " + ip);
        return new LoginResponse(jwt.issue(user), jwt.expirySeconds(), AdminUserView.of(user));
    }

    /** Second step: the 6-digit code from the authenticator app. */
    @Transactional
    public LoginResponse verifyTwoFactor(com.rsvediq.dto.Dtos.TwoFactorLoginRequest req, String ip) {
        var claims = jwt.parse(req.challenge()).filter(c -> "2fa".equals(c.get("typ", String.class)))
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Login expired. Enter your password again."));
        AdminUser user = admins.findById(Long.parseLong(claims.getSubject()))
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Login expired. Enter your password again."));
        limiter.check(ip, user.getEmail() + "#2fa");
        Integer ver = claims.get("ver", Integer.class);
        if (!user.isActive() || ver == null || ver != user.getTokenVersion()) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Login expired. Enter your password again.");
        }
        if (!totp.verify(user.getTotpSecret(), req.code())) {
            limiter.failed(ip, user.getEmail() + "#2fa");
            throw ApiException.badRequest("Wrong code. Check the time on your phone and try again.");
        }
        limiter.succeeded(ip, user.getEmail() + "#2fa");
        limiter.succeeded(ip, user.getEmail());
        user.setLastLoginAt(LocalDateTime.now());
        activity.record("LOGIN", "Admin", user.getId(), user.getEmail() + " (2-step) from " + ip);
        return new LoginResponse(jwt.issue(user), jwt.expirySeconds(), AdminUserView.of(user));
    }

    /** Step 1 of turning on 2-step login: a new secret + QR link (not active until confirmed). */
    @Transactional
    public java.util.Map<String, Object> startTwoFactor(Long id) {
        AdminUser u = find(id);
        if (u.isTotpEnabled()) {
            throw ApiException.badRequest("2-step login is already on");
        }
        String secret = totp.newSecret();
        u.setTotpSecret(secret);
        return java.util.Map.of("secret", secret, "uri", totp.otpAuthUri(secret, u.getEmail(), "RS Vediq Admin"));
    }

    @Transactional
    public AdminUserView confirmTwoFactor(Long id, String code) {
        AdminUser u = find(id);
        if (u.getTotpSecret() == null || !totp.verify(u.getTotpSecret(), code)) {
            throw ApiException.badRequest("Wrong code. Scan the QR again and enter the current 6-digit code.");
        }
        u.setTotpEnabled(true);
        activity.record("2FA_ON", "Admin", u.getId(), "2-step login turned on");
        return AdminUserView.of(u);
    }

    @Transactional
    public AdminUserView disableTwoFactor(Long id, String code) {
        AdminUser u = find(id);
        if (u.isTotpEnabled() && !totp.verify(u.getTotpSecret(), code)) {
            throw ApiException.badRequest("Wrong code");
        }
        u.setTotpEnabled(false);
        u.setTotpSecret(null);
        activity.record("2FA_OFF", "Admin", u.getId(), "2-step login turned off");
        return AdminUserView.of(u);
    }

    public AdminUserView me(Long id) {
        return AdminUserView.of(find(id));
    }

    @Transactional
    public AdminUserView updateProfile(Long id, ProfileRequest req) {
        AdminUser u = find(id);
        u.setName(req.name().strip());
        return AdminUserView.of(u);
    }

    /** Changing the password logs out every other session of this admin. */
    @Transactional
    public LoginResponse changePassword(Long id, ChangePasswordRequest req) {
        AdminUser u = find(id);
        if (!encoder.matches(req.currentPassword(), u.getPasswordHash())) {
            throw ApiException.badRequest("Current password is wrong");
        }
        AdminUserService.checkStrength(req.newPassword());
        u.setPasswordHash(encoder.encode(req.newPassword()));
        u.setTokenVersion(u.getTokenVersion() + 1);
        activity.record("PASSWORD", "Admin", u.getId(), "Changed own password");
        return new LoginResponse(jwt.issue(u), jwt.expirySeconds(), AdminUserView.of(u));
    }

    private AdminUser find(Long id) {
        return admins.findById(id).orElseThrow(() -> ApiException.notFound("Admin"));
    }
}
