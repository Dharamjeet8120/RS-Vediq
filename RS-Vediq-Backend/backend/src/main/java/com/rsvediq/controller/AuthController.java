package com.rsvediq.controller;

import com.rsvediq.dto.Dtos.ChangePasswordRequest;
import com.rsvediq.dto.Dtos.LoginRequest;
import com.rsvediq.dto.Dtos.ProfileRequest;
import com.rsvediq.dto.Views.AdminUserView;
import com.rsvediq.dto.Views.LoginResponse;
import com.rsvediq.security.AdminPrincipal;
import com.rsvediq.service.AuthService;
import com.rsvediq.util.ClientIp;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService auth;

    public AuthController(AuthService auth) {
        this.auth = auth;
    }

    @PostMapping("/login")
    public Object login(@Valid @RequestBody LoginRequest req, HttpServletRequest http) {
        return auth.login(req, ClientIp.of(http));
    }

    @PostMapping("/login/verify")
    public LoginResponse verify(@Valid @RequestBody com.rsvediq.dto.Dtos.TwoFactorLoginRequest req, HttpServletRequest http) {
        return auth.verifyTwoFactor(req, ClientIp.of(http));
    }

    @PostMapping("/2fa/setup")
    public java.util.Map<String, Object> setup2fa(@AuthenticationPrincipal AdminPrincipal me) {
        return auth.startTwoFactor(me.id());
    }

    @PostMapping("/2fa/enable")
    public AdminUserView enable2fa(@AuthenticationPrincipal AdminPrincipal me, @Valid @RequestBody com.rsvediq.dto.Dtos.TotpCodeRequest req) {
        return auth.confirmTwoFactor(me.id(), req.code());
    }

    @PostMapping("/2fa/disable")
    public AdminUserView disable2fa(@AuthenticationPrincipal AdminPrincipal me, @Valid @RequestBody com.rsvediq.dto.Dtos.TotpCodeRequest req) {
        return auth.disableTwoFactor(me.id(), req.code());
    }

    @GetMapping("/me")
    public AdminUserView me(@AuthenticationPrincipal AdminPrincipal me) {
        return auth.me(me.id());
    }

    @PutMapping("/me")
    public AdminUserView profile(@AuthenticationPrincipal AdminPrincipal me, @Valid @RequestBody ProfileRequest req) {
        return auth.updateProfile(me.id(), req);
    }

    @PostMapping("/change-password")
    public LoginResponse changePassword(@AuthenticationPrincipal AdminPrincipal me,
                                        @Valid @RequestBody ChangePasswordRequest req) {
        return auth.changePassword(me.id(), req);
    }
}
