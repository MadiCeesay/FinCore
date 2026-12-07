package com.woolu.auth;

import com.woolu.common.ApiException;
import com.woolu.config.AppProperties;
import com.woolu.member.Member;
import com.woolu.member.MemberRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;

/**
 * Checks a member's PIN. Runs in its own transaction so a failed attempt is counted even when the
 * payment that asked for the PIN is rolled back.
 */
@Service
public class PinVerifier {

    private static final Set<String> WEAK_PINS = Set.of(
            "0000", "1111", "2222", "3333", "4444", "5555", "6666", "7777", "8888", "9999",
            "1234", "4321", "0123", "2345", "3456", "4567", "5678", "6789", "9876", "1212");

    private final MemberRepository members;
    private final PasswordEncoder encoder;
    private final AppProperties props;

    public PinVerifier(MemberRepository members, PasswordEncoder encoder, AppProperties props) {
        this.members = members;
        this.encoder = encoder;
        this.props = props;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW, noRollbackFor = ApiException.class)
    public void verify(UUID memberId, String pin) {
        Member member = members.findById(memberId).orElseThrow(() -> ApiException.notFound("Member"));
        if (!member.hasPin()) {
            throw ApiException.forbidden("PIN_NOT_SET", "Create a PIN first");
        }
        Instant now = Instant.now();
        if (member.getPinLockedUntil() != null && member.getPinLockedUntil().isAfter(now)) {
            throw new ApiException(HttpStatus.LOCKED, "PIN_LOCKED", "Too many wrong PINs. Try again later.");
        }
        if (pin != null && encoder.matches(pin, member.getPinHash())) {
            member.setFailedPinAttempts(0);
            member.setPinLockedUntil(null);
            return;
        }
        int failed = member.getFailedPinAttempts() + 1;
        int max = props.getPin().getMaxAttempts();
        if (failed >= max) {
            member.setFailedPinAttempts(0);
            member.setPinLockedUntil(now.plus(props.getPin().getLockDuration()));
            throw new ApiException(HttpStatus.LOCKED, "PIN_LOCKED", "Too many wrong PINs. Try again later.");
        }
        member.setFailedPinAttempts(failed);
        throw ApiException.unprocessable("WRONG_PIN", "Wrong PIN. " + (max - failed) + " attempts left.");
    }

    public String hashNewPin(String pin) {
        if (pin == null || !pin.matches("\\d{4}")) {
            throw ApiException.badRequest("INVALID_PIN", "PIN must be 4 digits");
        }
        if (WEAK_PINS.contains(pin)) {
            throw ApiException.badRequest("WEAK_PIN", "Choose a PIN that is harder to guess");
        }
        return encoder.encode(pin);
    }
}
