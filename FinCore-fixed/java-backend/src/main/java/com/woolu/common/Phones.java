package com.woolu.common;

import org.springframework.http.HttpStatus;

/** Normalises Gambian phone numbers to +220XXXXXXX. */
public final class Phones {

    private Phones() {
    }

    public static String normalize(String raw) {
        if (raw == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_PHONE", "Phone number is required");
        }
        String digits = raw.replaceAll("[^0-9]", "");
        if (digits.startsWith("00220")) {
            digits = digits.substring(5);
        } else if (digits.startsWith("220") && digits.length() == 10) {
            digits = digits.substring(3);
        }
        if (digits.length() != 7) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_PHONE", "Enter a 7-digit Gambian number");
        }
        return "+220" + digits;
    }
}
