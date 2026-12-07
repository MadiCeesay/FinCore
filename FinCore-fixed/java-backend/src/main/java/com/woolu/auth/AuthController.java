package com.woolu.auth;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Auth")
@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final AuthService auth;

    public AuthController(AuthService auth) {
        this.auth = auth;
    }

    @Operation(summary = "Send a 6-digit code by SMS")
    @PostMapping("/otp/request")
    public AuthDtos.OtpRequested requestOtp(@Valid @RequestBody AuthDtos.OtpRequest request) {
        return auth.requestOtp(request.phone());
    }

    @Operation(summary = "Check the code; returns a short-lived setup token")
    @PostMapping("/otp/verify")
    public AuthDtos.OtpVerified verifyOtp(@Valid @RequestBody AuthDtos.OtpVerify request) {
        return auth.verifyOtp(request.phone(), request.code());
    }

    @Operation(summary = "Create a PIN (needs the setup token)")
    @PostMapping("/pin")
    public AuthDtos.TokenResponse createPin(@AuthenticationPrincipal Jwt jwt,
                                            @Valid @RequestBody AuthDtos.CreatePin request) {
        return auth.createPin(CurrentMember.id(jwt), request);
    }

    @Operation(summary = "Log in with an existing PIN (needs the setup token)")
    @PostMapping("/pin/login")
    public AuthDtos.TokenResponse pinLogin(@AuthenticationPrincipal Jwt jwt,
                                           @Valid @RequestBody AuthDtos.PinLogin request) {
        return auth.pinLogin(CurrentMember.id(jwt), request.pin());
    }

    @Operation(summary = "Get a new access token (needs the refresh token)")
    @PostMapping("/refresh")
    public AuthDtos.TokenResponse refresh(@AuthenticationPrincipal Jwt jwt) {
        return auth.refresh(CurrentMember.id(jwt));
    }
}
