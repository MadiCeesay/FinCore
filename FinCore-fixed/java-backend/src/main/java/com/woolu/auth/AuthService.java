package com.woolu.auth;

import com.woolu.common.ApiException;
import com.woolu.common.Hashing;
import com.woolu.common.Phones;
import com.woolu.common.References;
import com.woolu.config.AppProperties;
import com.woolu.member.Member;
import com.woolu.member.MemberRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.MessageDigest;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

@Service
public class AuthService {

    private static final String DEV_CODE = "123456";

    private final OtpCodeRepository otps;
    private final MemberRepository members;
    private final SmsSender sms;
    private final TokenService tokens;
    private final PinVerifier pins;
    private final AppProperties props;

    public AuthService(OtpCodeRepository otps, MemberRepository members, SmsSender sms,
                       TokenService tokens, PinVerifier pins, AppProperties props) {
        this.otps = otps;
        this.members = members;
        this.sms = sms;
        this.tokens = tokens;
        this.pins = pins;
        this.props = props;
    }

    @Transactional
    public AuthDtos.OtpRequested requestOtp(String rawPhone) {
        String phone = Phones.normalize(rawPhone);
        Instant now = Instant.now();
        Optional<OtpCode> latest = otps.findFirstByPhoneOrderByCreatedAtDesc(phone);
        if (latest.isPresent() && latest.get().getCreatedAt().plus(props.getOtp().getResendCooldown()).isAfter(now)) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "OTP_TOO_SOON",
                    "Please wait a moment before asking for a new code");
        }
        boolean devMode = props.getOtp().isDevMode();
        String code = devMode ? DEV_CODE : References.digits(6);
        otps.save(new OtpCode(phone, hash(phone, code), now.plus(props.getOtp().getTtl())));
        sms.send(phone, "Your Woolu code is " + code + ". Never share it, not even with Woolu staff.");
        return new AuthDtos.OtpRequested(phone, props.getOtp().getTtl().toSeconds(), devMode);
    }

    @Transactional(noRollbackFor = ApiException.class)
    public AuthDtos.OtpVerified verifyOtp(String rawPhone, String code) {
        String phone = Phones.normalize(rawPhone);
        OtpCode otp = otps.findFirstByPhoneOrderByCreatedAtDesc(phone)
                .filter(o -> !o.isConsumed() && o.getExpiresAt().isAfter(Instant.now()))
                .orElseThrow(() -> ApiException.badRequest("OTP_EXPIRED", "This code has expired. Ask for a new one."));
        if (otp.getAttempts() >= props.getOtp().getMaxAttempts()) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "OTP_LOCKED", "Too many wrong codes. Ask for a new one.");
        }
        if (!constantTimeEquals(otp.getCodeHash(), hash(phone, code))) {
            otp.setAttempts(otp.getAttempts() + 1);
            throw ApiException.badRequest("OTP_WRONG", "That code is not right");
        }
        otp.setConsumed(true);

        boolean isNew = false;
        Member member = members.findByPhone(phone).orElse(null);
        if (member == null) {
            member = members.save(new Member(phone));
            isNew = true;
        }
        if (member.getStatus() != Member.Status.ACTIVE) {
            throw ApiException.forbidden("MEMBER_NOT_ACTIVE", "This account is not active. Contact your institution.");
        }
        return new AuthDtos.OtpVerified(tokens.setupToken(member.getId()), member.hasPin(), isNew, member.getFullName());
    }

    @Transactional
    public AuthDtos.TokenResponse createPin(UUID memberId, AuthDtos.CreatePin request) {
        Member member = members.findById(memberId).orElseThrow(() -> ApiException.notFound("Member"));
        if (member.hasPin()) {
            throw new ApiException(HttpStatus.CONFLICT, "PIN_ALREADY_SET", "You already have a PIN. Log in with it.");
        }
        String name = request.fullName() == null ? null : request.fullName().trim();
        if (member.getFullName() == null) {
            if (name == null || name.length() < 2) {
                throw ApiException.badRequest("NAME_REQUIRED", "Enter your full name");
            }
            member.setFullName(name);
        }
        member.setPinHash(pins.hashNewPin(request.pin()));
        return tokens.memberTokens(member.getId());
    }

    public AuthDtos.TokenResponse pinLogin(UUID memberId, String pin) {
        pins.verify(memberId, pin);
        return tokens.memberTokens(memberId);
    }

    @Transactional(readOnly = true)
    public AuthDtos.TokenResponse refresh(UUID memberId) {
        Member member = members.findById(memberId).orElseThrow(() -> ApiException.notFound("Member"));
        if (member.getStatus() != Member.Status.ACTIVE || !member.hasPin()) {
            throw ApiException.forbidden("MEMBER_NOT_ACTIVE", "Please sign in again");
        }
        return tokens.memberTokens(memberId);
    }

    private static String hash(String phone, String code) {
        return Hashing.sha256Hex(phone + ":" + code);
    }

    private static boolean constantTimeEquals(String a, String b) {
        return MessageDigest.isEqual(a.getBytes(StandardCharsets.UTF_8), b.getBytes(StandardCharsets.UTF_8));
    }
}
