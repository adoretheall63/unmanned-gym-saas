package com.hiking.gymsaas.account.controller;

import com.hiking.gymsaas.account.model.dto.AuthRequests;
import com.hiking.gymsaas.account.model.vo.AuthViews;
import com.hiking.gymsaas.account.service.AuthService;
import com.hiking.gymsaas.common.web.ApiResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.context.annotation.Profile;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** §20.1/§20.2 手机号挑战与手机号登录（公开入口，响应不可缓存）。 */
@RestController
@Profile("!bootstrap")
@RequestMapping("/app/auth")
public class PhoneAuthController {
    private final AuthService auth;

    public PhoneAuthController(AuthService auth) { this.auth = auth; }

    @PostMapping("/phone-challenges")
    public ResponseEntity<ApiResponse<AuthViews.PhoneChallenge>> challenge(
            @RequestHeader(value = "Idempotency-Key", required = false) String key,
            @Valid @RequestBody AuthRequests.PhoneChallenge input,
            HttpServletRequest request, HttpServletResponse response) {
        response.setHeader("Cache-Control", "no-store");
        var issued = auth.phoneChallenge(input, key, request.getRemoteAddr());
        return ResponseEntity.status(202).header("Cache-Control", "no-store").body(ApiResponse.ok(issued));
    }

    @PostMapping("/phone-login")
    public ResponseEntity<ApiResponse<AuthViews.CustomerToken>> login(
            @RequestHeader(value = "Idempotency-Key", required = false) String key,
            @Valid @RequestBody AuthRequests.PhoneLogin input,
            HttpServletResponse response) {
        response.setHeader("Cache-Control", "no-store");
        var token = auth.phoneLogin(input, key);
        return ResponseEntity.ok().header("Cache-Control", "no-store").body(ApiResponse.ok(token));
    }
}
