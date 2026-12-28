package com.agendamentoestetica.client.validation;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class CpfTests {

    private final Cpf.Validator validator = new Cpf.Validator();

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"529.982.247-25", "52998224725", "111.444.777-35"})
    void acceptsValidNumbers(String cpf) {
        assertThat(validator.isValid(cpf, null)).isTrue();
    }

    @ParameterizedTest
    @ValueSource(strings = {"529.982.247-26", "111.111.111-11", "5299822472", "529982247255", "abc", " "})
    void rejectsInvalidNumbers(String cpf) {
        assertThat(validator.isValid(cpf, null)).isFalse();
    }

    @ParameterizedTest
    @CsvSource({
        "+55 (11) 98765-4321, 11987654321",
        "(11) 98765-4321, 11987654321",
        "+55 11 3333-4444, 1133334444",
        "(55) 3333-4444, 5533334444"
    })
    void comparesPhonesWithoutTheCountryCode(String phone, String expected) {
        assertThat(Digits.ofPhone(phone)).isEqualTo(expected);
    }
}
