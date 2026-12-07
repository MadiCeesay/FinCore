package com.woolu;

import com.woolu.account.AccountNumbers;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class AccountNumbersTest {

    @Test
    void checkDigitCatchesTypos() {
        assertThat(AccountNumbers.isValid("7992739875")).isTrue();
        assertThat(AccountNumbers.isValid("7992739871")).isFalse();
        assertThat(AccountNumbers.isValid("7992739785")).isFalse();
        assertThat(AccountNumbers.isValid("799273987")).isFalse();
        assertThat(AccountNumbers.isValid("79927398a5")).isFalse();
    }
}
