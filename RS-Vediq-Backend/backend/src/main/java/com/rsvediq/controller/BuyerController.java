package com.rsvediq.controller;

import com.rsvediq.dto.Dtos.BuyerLoginRequest;
import com.rsvediq.dto.Dtos.BuyerProfileRequest;
import com.rsvediq.dto.Dtos.BuyerRegisterRequest;
import com.rsvediq.dto.Views.BuyerLoginResponse;
import com.rsvediq.security.BuyerPrincipal;
import com.rsvediq.service.BuyerService;
import com.rsvediq.util.ClientIp;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/** Buyer accounts on the public website. */
@RestController
@RequestMapping("/api/buyer")
public class BuyerController {

    private final BuyerService buyers;

    public BuyerController(BuyerService buyers) {
        this.buyers = buyers;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> register(@Valid @RequestBody BuyerRegisterRequest req) {
        return buyers.register(req);
    }

    @PostMapping("/login")
    public BuyerLoginResponse login(@Valid @RequestBody BuyerLoginRequest req, HttpServletRequest http) {
        return buyers.login(req, ClientIp.of(http));
    }

    @GetMapping("/me")
    public Map<String, Object> me(@AuthenticationPrincipal BuyerPrincipal me) {
        return com.rsvediq.dto.Views.buyerSelf(buyers.me(me.id()));
    }

    @PutMapping("/me")
    public Map<String, Object> update(@AuthenticationPrincipal BuyerPrincipal me, @Valid @RequestBody BuyerProfileRequest req) {
        return com.rsvediq.dto.Views.buyerSelf(buyers.updateProfile(me.id(), req));
    }

    @GetMapping("/prices")
    public Map<String, Object> prices(@AuthenticationPrincipal BuyerPrincipal me) {
        return buyers.prices(me.id());
    }

    @GetMapping("/documents")
    public Map<String, Object> documents(@AuthenticationPrincipal BuyerPrincipal me) {
        return buyers.myDocuments(me.id());
    }
}
