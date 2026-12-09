package com.woolu.auth;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public final class AuthDtos {

    private AuthDtos() {
    }

    public record OtpRequest(@NotBlank String phone) {
    }

    public record OtpRequested(String phone, long expiresInSeconds, boolean devMode) {
    }

    public record OtpVerify(@NotBlank String phone, @NotBlank @Pattern(regexp = "\\d{6}", message = "Enter the 6-digit code") String code) {
    }

    /** setupToken may only be used to create a PIN (hasPin=false) or log in with one (hasPin=true). */
    public record OtpVerified(String setupToken, boolean hasPin, boolean newMember, String fullName) {
    }

    public record CreatePin(@NotBlank @Pattern(regexp = "\\d{4}", message = "PIN must be 4 digits") String pin,
                            @Size(max = 120) String fullName) {
    }

    public record PinLogin(@NotBlank @Pattern(regexp = "\\d{4}", message = "PIN must be 4 digits") String pin) {
    }

    public record TokenResponse(String accessToken, String refreshToken, long expiresInSeconds) {
    }
}
