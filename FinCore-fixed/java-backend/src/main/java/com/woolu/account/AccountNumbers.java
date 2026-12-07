package com.woolu.account;

import com.woolu.common.References;
import org.springframework.stereotype.Component;

/** 10-digit account numbers: 9 random digits plus a Luhn check digit, so typos are caught. */
@Component
public class AccountNumbers {

    private final AccountRepository accounts;

    public AccountNumbers(AccountRepository accounts) {
        this.accounts = accounts;
    }

    public String next() {
        for (int i = 0; i < 20; i++) {
            String body = References.digits(9);
            String number = body + luhnDigit(body);
            if (!accounts.existsByAccountNumber(number)) {
                return number;
            }
        }
        throw new IllegalStateException("Could not generate a unique account number");
    }

    public static boolean isValid(String number) {
        if (number == null || !number.matches("\\d{10}")) {
            return false;
        }
        return luhnDigit(number.substring(0, 9)) == number.charAt(9) - '0';
    }

    static int luhnDigit(String body) {
        int sum = 0;
        boolean doubleIt = true;
        for (int i = body.length() - 1; i >= 0; i--) {
            int d = body.charAt(i) - '0';
            if (doubleIt) {
                d *= 2;
                if (d > 9) {
                    d -= 9;
                }
            }
            sum += d;
            doubleIt = !doubleIt;
        }
        return (10 - (sum % 10)) % 10;
    }
}
