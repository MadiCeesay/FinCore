package com.woolu.auth;

import com.woolu.config.AppProperties;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

@Service
public class TokenService {

    public static final String SCOPE_MEMBER = "member";
    public static final String SCOPE_PIN_SETUP = "pin_setup";
    public static final String SCOPE_REFRESH = "refresh";

    private final JwtEncoder encoder;
    private final AppProperties props;

    public TokenService(JwtEncoder encoder, AppProperties props) {
        this.encoder = encoder;
        this.props = props;
    }

    public String issue(UUID memberId, String scope, Duration ttl) {
        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(props.getJwt().getIssuer())
                .issuedAt(now)
                .expiresAt(now.plus(ttl))
                .subject(memberId.toString())
                .claim("scope", scope)
                .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        return encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }

    public String setupToken(UUID memberId) {
        return issue(memberId, SCOPE_PIN_SETUP, props.getJwt().getSetupTtl());
    }

    public AuthDtos.TokenResponse memberTokens(UUID memberId) {
        Duration accessTtl = props.getJwt().getAccessTtl();
        return new AuthDtos.TokenResponse(
                issue(memberId, SCOPE_MEMBER, accessTtl),
                issue(memberId, SCOPE_REFRESH, props.getJwt().getRefreshTtl()),
                accessTtl.toSeconds());
    }
}
