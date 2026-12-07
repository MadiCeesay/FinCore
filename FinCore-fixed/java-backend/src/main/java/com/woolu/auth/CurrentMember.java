package com.woolu.auth;

import org.springframework.security.oauth2.jwt.Jwt;

import java.util.UUID;

public final class CurrentMember {

    private CurrentMember() {
    }

    public static UUID id(Jwt jwt) {
        return UUID.fromString(jwt.getSubject());
    }
}
